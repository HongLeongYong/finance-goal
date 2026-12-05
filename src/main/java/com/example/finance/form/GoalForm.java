package com.example.finance.form;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class GoalForm {

    @NotBlank(message = "請幫目標取個名字")
    @Size(max = 50)
    private String name;

    @NotNull(message = "請填目標金額")
    @DecimalMin(value = "1", message = "目標金額要大於 0")
    private BigDecimal targetAmount;

    // ===== 試算假設（空白 = 自動帶入）=====

    @DecimalMin(value = "0", message = "本金不能是負的")
    private BigDecimal principalOverride;

    private BigDecimal monthlySavingOverride;

    @DecimalMin(value = "-20", message = "年報酬最低 -20%")
    @DecimalMax(value = "50", message = "年報酬最高 50%")
    private BigDecimal annualReturnOverride;

    @DecimalMin(value = "0", message = "通膨率不能是負的")
    @DecimalMax(value = "20", message = "通膨率最高 20%")
    private BigDecimal inflationRate;

    // ===== Getters & Setters =====

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getTargetAmount() { return targetAmount; }
    public void setTargetAmount(BigDecimal targetAmount) { this.targetAmount = targetAmount; }

    public BigDecimal getPrincipalOverride() { return principalOverride; }
    public void setPrincipalOverride(BigDecimal principalOverride) { this.principalOverride = principalOverride; }

    public BigDecimal getMonthlySavingOverride() { return monthlySavingOverride; }
    public void setMonthlySavingOverride(BigDecimal monthlySavingOverride) { this.monthlySavingOverride = monthlySavingOverride; }

    public BigDecimal getAnnualReturnOverride() { return annualReturnOverride; }
    public void setAnnualReturnOverride(BigDecimal annualReturnOverride) { this.annualReturnOverride = annualReturnOverride; }

    public BigDecimal getInflationRate() { return inflationRate; }
    public void setInflationRate(BigDecimal inflationRate) { this.inflationRate = inflationRate; }
}
