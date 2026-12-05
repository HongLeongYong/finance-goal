package com.example.finance.service;

import com.example.finance.form.GoalForm;
import com.example.finance.model.Goal;
import com.example.finance.model.GoalMode;
import com.example.finance.model.GoalTargetType;
import com.example.finance.model.PrincipalMode;
import com.example.finance.repository.GoalRepository;
import com.example.finance.service.GoalCalculator.YearPoint;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 目標：新增 / 修改 / 刪除，以及依畫面輸入值計算「存到目標需要幾年」。 */
@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final Clock clock;

    public GoalService(GoalRepository goalRepository, Clock clock) {
        this.goalRepository = goalRepository;
        this.clock = clock;
    }

    // ===== CRUD =====

    
    //取得已儲存的紀錄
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

        // 相容資料庫 NOT NULL 欄位，固定存為 MANUAL
        g.setPrincipalMode(PrincipalMode.MANUAL);
        g.setPrincipalOverride(f.getPrincipalOverride());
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

    // ===== 試算（存到目標，需要幾年？）=====

    public record Assumptions(
            BigDecimal principal,
            BigDecimal monthlySaving,
            BigDecimal annualReturnPct,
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
    public List<GoalResult> evaluateAll() {
        return goals().stream().map(this::evaluate).toList();
    }

    @Transactional(readOnly = true)
    public GoalResult evaluate(Goal g) {
        // 純粹讀取畫面上輸入的值，空白則視為 0
        BigDecimal principal = g.getPrincipalOverride() != null ? g.getPrincipalOverride() : BigDecimal.ZERO;
        BigDecimal saving = g.getMonthlySavingOverride() != null ? g.getMonthlySavingOverride() : BigDecimal.ZERO;
        BigDecimal returnPct = g.getAnnualReturnOverride() != null ? g.getAnnualReturnOverride() : BigDecimal.ZERO;

        Assumptions a = new Assumptions(principal, saving, returnPct, g.getInflationRate());

        double pv = a.principal().doubleValue();
        double pmt = a.monthlySaving().doubleValue();
        double rate = a.effectiveRate();
        BigDecimal target = g.getTargetAmount();
        double fvTarget = target == null ? 0 : target.doubleValue();

        // 計算畫面上達成的百分比進度
        BigDecimal progress = (target == null || target.signum() <= 0) ? null
                : a.principal().max(BigDecimal.ZERO).divide(target, 4, RoundingMode.HALF_UP);
        
        // 計算需要幾個月達成
        Integer monthsAtPace = target == null ? null : GoalCalculator.monthsToTarget(pv, pmt, rate, fvTarget);
        
        //計算達成日期
        LocalDate reachDate = monthsAtPace == null ? null : LocalDate.now(clock).plusMonths(monthsAtPace);

        String headline;
        String subline;
        if (monthsAtPace == null) {
            headline = "照目前速度，100 年內達不到";
            subline = pmt <= 0 ? "每月可存為 " + money(pmt) + "，請輸入大於 0 的每月存入金額" : "可嘗試提高每月可存金額或預期報酬率";
        } else if (monthsAtPace == 0) {
            headline = "已經達成了 🎉";
            subline = "目前本金 " + money(pv) + " 已超過目標 " + money(target);
        } else {
            headline = "約需 " + duration(monthsAtPace);
            subline = "預計 " + reachDate.getYear() + " 年 " + reachDate.getMonthValue() + " 月達成";
        }
        
        //如果100年達不到只顯示30年，最少顯示1年最多顯示60年
        int horizon = monthsAtPace == null ? 30 : Math.max(1, Math.min(60, (monthsAtPace + 11) / 12));
        
        //計算每年度金額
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
