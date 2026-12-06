package com.example.finance.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalTime;

// 第四步驟
/**
 * 你的時間值多少錢。
 *
 * 每天工時 = 下班 − 上班 − 午休分鐘數
 * 每月工時 = 每月上班天數 × 每天工時
 * 時薪 = 月薪 ÷ 每月工時；分薪 = 時薪 ÷ 60；秒薪 = 時薪 ÷ 3600
 */
public record PayRate(
        BigDecimal monthlySalary,
        int workDaysPerMonth,
        LocalTime workStartTime,
        LocalTime workEndTime,
        int breakMinutes) {

    /** 計算時保留 6 位小數 */
    private static final int SCALE = 6;

    /** 每天實際工作幾分鐘（扣掉午休） */
    public long workMinutesPerDay() {
        long minutes = Duration.between(workStartTime, workEndTime).toMinutes() - breakMinutes;
        return Math.max(minutes, 0);
    }

    /** 每月工作幾小時 */
    public BigDecimal hoursPerMonth() {
        return BigDecimal.valueOf(workMinutesPerDay() * workDaysPerMonth)
                .divide(BigDecimal.valueOf(60), SCALE, RoundingMode.HALF_UP);
    }

    /** 月薪大於 0 而且有工時，才算得出時薪（避免除以 0） */
    public boolean isConfigured() {
        return monthlySalary.signum() > 0 && hoursPerMonth().signum() > 0;
    }

    public BigDecimal perHour() {
        if (!isConfigured()) {
            return BigDecimal.ZERO;
        }
        return monthlySalary.divide(hoursPerMonth(), SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal perMinute() {
        return perHour().divide(BigDecimal.valueOf(60), SCALE, RoundingMode.HALF_UP);
    }

    /** 這筆錢要工作幾分鐘（四捨五入）；還沒設定薪水時回傳 -1 */
    public long workMinutes(BigDecimal amount) {
        if (!isConfigured() || amount == null) {
            return -1;
        }
        return amount.abs().divide(perMinute(), 0, RoundingMode.HALF_UP).longValue();
    }

    /** 例如「工作 30 分鐘」、「工作 2 小時 5 分」、「工作 3.2 天」 */
    public String describe(BigDecimal amount) {
        long minutes = workMinutes(amount);
        if (minutes < 0) {
            return "";
        }
        if (minutes < 1) {
            return "工作不到 1 分鐘";
        }
        if (minutes < 60) {
            return "工作 " + minutes + " 分鐘";
        }
        // 合併時補上：2 天以上改用「天」（finance_goal 的首頁、記帳頁原本就這樣顯示）
        long minutesPerDay = workMinutesPerDay();
        if (minutes >= minutesPerDay * 2) {
            BigDecimal days = BigDecimal.valueOf(minutes)
                    .divide(BigDecimal.valueOf(minutesPerDay), 1, RoundingMode.HALF_UP);
            return "工作 " + days.stripTrailingZeros().toPlainString() + " 天";
        }
        long h = minutes / 60;
        long m = minutes % 60;
        return m == 0 ? "工作 " + h + " 小時" : "工作 " + h + " 小時 " + m + " 分";
    }

    // ===== 合併時補上：finance_goal 其他頁面在用的方法 =====

    /** 秒薪：首頁「今天已經賺了」每 0.1 秒跳動用 */
    public BigDecimal perSecond() {
        return perHour().divide(BigDecimal.valueOf(3600), SCALE, RoundingMode.HALF_UP);
    }

    /** 每天工時（小時，兩位小數）：設定頁顯示、記帳表單的前端換算用 */
    public BigDecimal workHoursPerDay() {
        return BigDecimal.valueOf(workMinutesPerDay()).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    /** 給畫面直接寫數字用，例如設定頁的 describe(150L) */
    public String describe(long amount) {
        return describe(BigDecimal.valueOf(amount));
    }
}
