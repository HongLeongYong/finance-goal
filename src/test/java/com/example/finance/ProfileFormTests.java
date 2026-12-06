package com.example.finance;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.finance.form.ProfileForm;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** 只測驗證規則，不需要啟動 Spring */
class ProfileFormTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    /** 一份全部填對的表單：月薪 42,000、22 天、08:30–17:00、午休 75 分鐘 */
    private ProfileForm validForm() {
        ProfileForm f = new ProfileForm();
        f.setMonthlySalary(new BigDecimal("42000"));
        f.setWorkDaysPerMonth(22);
        f.setWorkStartTime(LocalTime.of(8, 30));
        f.setWorkEndTime(LocalTime.of(17, 0));
        f.setBreakMinutes(75);
        return f;
    }

    /** 檢查表單，回傳所有錯誤訊息 */
    private Set<String> errors(ProfileForm f) {
        Set<ConstraintViolation<ProfileForm>> violations = validator.validate(f);
        return violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
    }

    @Test
    void validFormHasNoErrors() {
        assertThat(errors(validForm())).isEmpty();
    }

    @Test
    void salaryIsRequired() {
        ProfileForm f = validForm();
        f.setMonthlySalary(null);
        assertThat(errors(f)).containsExactly("請輸入月薪");
    }

    @Test
    void salaryMustBeWholeNumber() {
        ProfileForm f = validForm();
        f.setMonthlySalary(new BigDecimal("42000.5"));
        assertThat(errors(f)).containsExactly("月薪請輸入整數（台幣不留小數）");
    }

    @Test
    void endMustBeAfterStart() {
        ProfileForm f = validForm();
        f.setWorkEndTime(LocalTime.of(8, 0));
        assertThat(errors(f)).containsExactly("下班時間要晚於上班時間");
    }

    @Test
    void breakMustBeShorterThanWorkDay() {
        ProfileForm f = validForm();
        f.setWorkStartTime(LocalTime.of(9, 0));
        f.setWorkEndTime(LocalTime.of(11, 0));   // 只上班 120 分鐘
        f.setBreakMinutes(120);
        assertThat(errors(f)).containsExactly("午休要比上班時間短");
    }

    @Test
    void breakCannotBeNegative() {
        ProfileForm f = validForm();
        f.setBreakMinutes(-10);
        assertThat(errors(f)).containsExactly("午休不能是負的");
    }
}
