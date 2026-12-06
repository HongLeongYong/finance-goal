package com.example.finance.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalTime;

// 第二步
/** 個人設定，整個系統只有一筆（id = 1） */
// 告訴 Hibernate「這個類別對應一張資料表」。沒有特別指定的話，表名就是類別名稱 Profile → profile。
@Entity
public class Profile {

    public static final int SINGLETON_ID = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id 是流水號（資料表是 AUTO_INCREMENT）
    private Integer id;

    /** 月薪（台幣，不留小數） */
    // @Column(name = "...")：Java 用駝峰式（monthlySalary），資料表用底線（monthly_salary），用這個把兩邊對起來。
    @Column(name = "monthly_salary", nullable = false, precision = 15, scale = 0)
    private BigDecimal monthlySalary = BigDecimal.ZERO;

    @Column(name = "work_days_per_month", nullable = false)
    private int workDaysPerMonth = 22;

    @Column(name = "work_start_time", nullable = false)
    private LocalTime workStartTime = LocalTime.of(8, 30);

    @Column(name = "work_end_time", nullable = false)
    private LocalTime workEndTime = LocalTime.of(17, 0);

    /** 午休幾分鐘，0 = 沒有午休 */
    @Column(name = "break_minutes", nullable = false)
    private int breakMinutes = 0;

    // ===== 合併時保留：股票頁（StockService、StockController）要用的手續費設定 =====

    /** 券商手續費折扣，0.6 = 6 折 */
    @Column(name = "fee_discount", nullable = false, precision = 4, scale = 2)
    private BigDecimal feeDiscount = new BigDecimal("0.60");

    /** 整股最低手續費（零股固定最低 1 元） */
    @Column(name = "min_fee", nullable = false)
    private int minFee = 20;

    // ===== getter / setter =====
    public Integer getId() { return id; }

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
