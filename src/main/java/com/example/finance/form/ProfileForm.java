package com.example.finance.form;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

// 第六步
/** 設定頁的表單：接住使用者輸入的值，並檢查有沒有填錯 */
// 欄位和 Profile.java 幾乎一樣，但沒有 id
public class ProfileForm {

    @NotNull(message = "請輸入月薪")
    @DecimalMin(value = "0", message = "月薪不能是負的")
    @Digits(integer = 15, fraction = 0, message = "月薪請輸入整數（台幣不留小數）")
    private BigDecimal monthlySalary;

    @Min(value = 1, message = "至少 1 天")
    @Max(value = 31, message = "最多 31 天")
    private int workDaysPerMonth = 22;

    @NotNull(message = "請輸入上班時間")
    @DateTimeFormat(pattern = "HH:mm")   // 網頁送來的是 "08:30" 這種字串，照這個格式轉成 LocalTime
    private LocalTime workStartTime;

    @NotNull(message = "請輸入下班時間")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime workEndTime;

    @Min(value = 0, message = "午休不能是負的")
    @Max(value = 240, message = "午休最多 240 分鐘")
    private int breakMinutes = 0;

    // ===== 合併時保留：股票手續費 =====

    /** 券商手續費折扣：0.6 = 6 折 */
    @NotNull(message = "請輸入手續費折扣")
    @DecimalMin(value = "0.1", message = "折扣最低 0.1（1 折）")
    @DecimalMax(value = "1", message = "折扣最高 1（不打折）")
    private BigDecimal feeDiscount = new BigDecimal("0.6");

    @Min(value = 0, message = "最低手續費不能是負的")
    @Max(value = 100, message = "最低手續費最多 100 元")
    private int minFee = 20;

    // ===== 跨欄位檢查：方法名稱要以 is 開頭，回傳 false 就算錯誤 =====

    @AssertTrue(message = "下班時間要晚於上班時間")
    public boolean isWorkPeriodValid() {
        if (workStartTime == null || workEndTime == null) {
            return true;   // 沒填已經由 @NotNull 報錯，這裡不重複
        }
        return workEndTime.isAfter(workStartTime);
    }

    @AssertTrue(message = "午休要比上班時間短")
    public boolean isBreakValid() {
        if (workStartTime == null || workEndTime == null || !workEndTime.isAfter(workStartTime)) {
            return true;   // 上下班時間本身有問題時，交給上面的檢查
        }
        long workMinutes = Duration.between(workStartTime, workEndTime).toMinutes();
        return breakMinutes < workMinutes;
    }

    // ===== getter / setter =====
    public BigDecimal getMonthlySalary() { return monthlySalary; }
    public void setMonthlySalary(BigDecimal monthlySalary) { this.monthlySalary = monthlySalary; }

    public int getWorkDaysPerMonth() { return workDaysPerMonth; }
    public void setWorkDaysPerMonth(int workDaysPerMonth) { this.workDaysPerMonth = workDaysPerMonth; }

    public LocalTime getWorkStartTime() { return workStartTime; }
    public void setWorkStartTime(LocalTime workStartTime) { this.workStartTime = workStartTime; }

    public LocalTime getWorkEndTime() { return workEndTime; }
    public void setWorkEndTime(LocalTime workEndTime) { this.workEndTime = workEndTime; }

    public int getBreakMinutes() { return breakMinutes; }
    public void setBreakMinutes(int breakMinutes) { this.breakMinutes = breakMinutes; }

    public BigDecimal getFeeDiscount() { return feeDiscount; }
    public void setFeeDiscount(BigDecimal feeDiscount) { this.feeDiscount = feeDiscount; }

    public int getMinFee() { return minFee; }
    public void setMinFee(int minFee) { this.minFee = minFee; }
}
