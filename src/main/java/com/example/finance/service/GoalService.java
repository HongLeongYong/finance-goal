package com.example.finance.service;

import com.example.finance.form.GoalForm;
import com.example.finance.model.Goal;
import com.example.finance.model.GoalMode;
import com.example.finance.model.GoalTargetType;
import com.example.finance.model.PrincipalMode;
import com.example.finance.repository.GoalRepository;
import com.example.finance.service.DepositCalculator.DepositView;
import com.example.finance.service.GoalCalculator.YearPoint;
import com.example.finance.service.LedgerService.MonthReport;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 目標：新增 / 修改 / 刪除，以及計算「存到目標需要幾年」（極簡版）。 */
@Service
public class GoalService {

    static final int SAVING_LOOKBACK_MONTHS = 3;
    public static final BigDecimal STOCK_EXPECTED_RETURN_PCT = BigDecimal.valueOf(5);

    private final GoalRepository goalRepository;
    private final NetWorthService netWorthService;
    private final LedgerService ledgerService;
    private final Clock clock;

    public GoalService(GoalRepository goalRepository, NetWorthService netWorthService,
            LedgerService ledgerService, Clock clock) {
        this.goalRepository = goalRepository;
        this.netWorthService = netWorthService;
        this.ledgerService = ledgerService;
        this.clock = clock;
    }

    // ===== CRUD =====

    @Transactional(readOnly = true)
    public List<Goal> goals() {
        return goalRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public Goal goal(Long id) {
        return goalRepository.findById(id).orElseThrow(() -> new NotFoundException("目標", id));
    }

    @Transactional
    public Goal save(Long id, GoalForm f) {
        Goal g = id == null ? new Goal() : goal(id);
        g.setName(f.getName().trim());
        g.setTargetType(GoalTargetType.AMOUNT);
        g.setTargetAmount(f.getTargetAmount());
        g.setMonthlyPassiveIncome(null);
        g.setWithdrawalRate(BigDecimal.valueOf(4));

        // 固定為「存到目標，需要幾年？」
        g.setMode(GoalMode.TIME_TO_TARGET);
        g.setYears(null);

        // 相容資料庫欄位：有填本金為 MANUAL，留白則為 AUTO
        if (f.getPrincipalOverride() != null) {
            g.setPrincipalMode(PrincipalMode.MANUAL);
            g.setPrincipalOverride(f.getPrincipalOverride());
        } else {
            g.setPrincipalMode(PrincipalMode.AUTO);
            g.setPrincipalOverride(null);
        }

        g.setMonthlySavingOverride(f.getMonthlySavingOverride());
        g.setAnnualReturnOverride(f.getAnnualReturnOverride());
        g.setInflationRate(f.getInflationRate());
        return goalRepository.save(g);
    }

    @Transactional
    public void delete(Long id) {
        goalRepository.delete(goal(id));
    }

    public static GoalForm toForm(Goal g) {
        GoalForm f = new GoalForm();
        f.setName(g.getName());
        f.setTargetAmount(g.getTargetAmount());
        f.setPrincipalOverride(g.getPrincipalOverride());
        f.setMonthlySavingOverride(g.getMonthlySavingOverride());
        f.setAnnualReturnOverride(g.getAnnualReturnOverride());
        f.setInflationRate(g.getInflationRate());
        return f;
    }

    // ===== 系統自動帶入的試算假設 =====

    public record Defaults(
            BigDecimal principal,
            BigDecimal monthlySaving,
            List<YearMonth> savingMonths,
            BigDecimal annualReturnPct) {

        public String savingBasis() {
            if (savingMonths.isEmpty()) {
                return "還沒有記帳資料";
            }
            return "近 " + savingMonths.size() + " 個月平均（"
                    + String.join("、", savingMonths.stream().map(m -> m.getYear() + "/" + m.getMonthValue()).toList()) + "）";
        }
    }

    @Transactional(readOnly = true)
    public Defaults defaults() {
        NetWorthService.AssetSummary summary = netWorthService.summary();

        YearMonth now = YearMonth.now(clock);
        List<YearMonth> used = new ArrayList<>();
        BigDecimal netSum = BigDecimal.ZERO;
        for (int i = SAVING_LOOKBACK_MONTHS - 1; i >= 0; i--) {
            YearMonth m = now.minusMonths(i);
            MonthReport r = ledgerService.report(m);
            if (r.income().signum() == 0 && r.expense().signum() == 0) {
                continue;
            }
            used.add(m);
            netSum = netSum.add(r.net());
        }
        BigDecimal months = BigDecimal.valueOf(Math.max(used.size(), 1));
        BigDecimal monthlySaving = netSum.divide(months, 0, RoundingMode.HALF_UP);

        BigDecimal totalAssets = summary.totalAssets();
        BigDecimal weighted = summary.stocks().multiply(STOCK_EXPECTED_RETURN_PCT);
        for (DepositView v : netWorthService.activeDeposits()) {
            weighted = weighted.add(v.assetValue().multiply(v.deposit().getAnnualRate()));
        }
        BigDecimal returnPct = totalAssets.signum() <= 0 ? BigDecimal.ZERO
                : weighted.divide(totalAssets, 3, RoundingMode.HALF_UP);

        return new Defaults(summary.netWorth(), monthlySaving, used, returnPct);
    }

    // ===== 試算（存到目標，需要幾年？）=====

    public record Assumptions(
            BigDecimal principal, String principalSource,
            BigDecimal monthlySaving, boolean savingAuto, String savingBasis,
            BigDecimal annualReturnPct, boolean returnAuto,
            BigDecimal inflationPct) {

        double nominalRate() {
            return annualReturnPct.doubleValue() / 100;
        }

        Double inflation() {
            return inflationPct == null ? null : inflationPct.doubleValue() / 100;
        }

        public double effectiveRate() {
            return GoalCalculator.realRate(nominalRate(), inflation());
        }

        public BigDecimal effectiveRatePct() {
            return BigDecimal.valueOf(effectiveRate() * 100).setScale(2, RoundingMode.HALF_UP);
        }
    }

    public record GoalResult(
            Goal goal,
            Assumptions assumptions,
            BigDecimal target,
            BigDecimal progress,
            String headline,
            String subline,
            Integer monthsNeeded,
            LocalDate reachDate,
            List<YearPoint> series) {

        public boolean hasTarget() {
            return target != null;
        }

        public int progressPercent() {
            return progress == null ? 0 : progress.multiply(BigDecimal.valueOf(100))
                    .min(BigDecimal.valueOf(100)).max(BigDecimal.ZERO).intValue();
        }
    }

    @Transactional(readOnly = true)
    public GoalResult evaluate(Goal g) {
        return evaluate(g, defaults());
    }

    @Transactional(readOnly = true)
    public List<GoalResult> evaluateAll() {
        Defaults d = defaults();
        return goals().stream().map(g -> evaluate(g, d)).toList();
    }

    GoalResult evaluate(Goal g, Defaults d) {
        boolean isManual = g.getPrincipalOverride() != null;
        BigDecimal principal = isManual ? g.getPrincipalOverride() : d.principal();
        String principalSource = isManual ? "手動輸入" : "淨資產";

        boolean savingAuto = g.getMonthlySavingOverride() == null;
        BigDecimal saving = savingAuto ? d.monthlySaving() : g.getMonthlySavingOverride();
        String savingBasis = savingAuto ? d.savingBasis() : "自訂";

        boolean returnAuto = g.getAnnualReturnOverride() == null;
        BigDecimal returnPct = returnAuto ? d.annualReturnPct() : g.getAnnualReturnOverride();

        Assumptions a = new Assumptions(
                principal, principalSource,
                saving, savingAuto, savingBasis,
                returnPct, returnAuto,
                g.getInflationRate());

        double pv = a.principal().doubleValue();
        double pmt = a.monthlySaving().doubleValue();
        double rate = a.effectiveRate();
        BigDecimal target = g.getTargetAmount();
        double fvTarget = target == null ? 0 : target.doubleValue();

        BigDecimal progress = (target == null || target.signum() <= 0) ? null
                : a.principal().max(BigDecimal.ZERO).divide(target, 4, RoundingMode.HALF_UP);

        Integer monthsAtPace = target == null ? null : GoalCalculator.monthsToTarget(pv, pmt, rate, fvTarget);
        LocalDate reachDate = monthsAtPace == null ? null : LocalDate.now(clock).plusMonths(monthsAtPace);

        String headline;
        String subline;
        if (monthsAtPace == null) {
            headline = "照目前速度，100 年內達不到";
            subline = pmt <= 0 ? "每月結餘是 " + money(pmt) + "，要先讓收入大於支出" : "可嘗試提高每月可存金額或預期報酬率";
        } else if (monthsAtPace == 0) {
            headline = "已經達成了 🎉";
            subline = "目前本金 " + money(pv) + " 已超過目標 " + money(target);
        } else {
            headline = "約需 " + duration(monthsAtPace);
            subline = "預計 " + reachDate.getYear() + " 年 " + reachDate.getMonthValue() + " 月達成";
        }

        int horizon = monthsAtPace == null ? 30 : Math.max(1, Math.min(60, (monthsAtPace + 11) / 12));
        List<YearPoint> series = GoalCalculator.yearlySeries(pv, pmt, rate, horizon);

        return new GoalResult(g, a, target, progress, headline, subline, monthsAtPace, reachDate, series);
    }

    // ===== 文字格式 =====

    static String money(double v) {
        String s = new DecimalFormat("#,##0").format(Math.abs(Math.round(v)));
        return (v < -0.5 ? "−$" : "$") + s;
    }

    static String money(BigDecimal v) {
        return money(v.doubleValue());
    }

    static String duration(int months) {
        int y = months / 12;
        int m = months % 12;
        if (y == 0) {
            return m + " 個月";
        }
        
        return m == 0 ? y + " 年" : y + " 年 " + m + " 個月";
    }
}
