package com.example.finance;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.finance.form.ProfileForm;
import com.example.finance.model.Profile;
import com.example.finance.repository.ProfileRepository;
import com.example.finance.service.PayRate;
import com.example.finance.service.ProfileService;
import java.math.BigDecimal;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")   // H2 記憶體資料庫，不會動到 MySQL
@Transactional            // 每個測試結束後自動還原資料
class ProfileServiceTests {

    @Autowired ProfileService profileService;
    @Autowired ProfileRepository profileRepository;

    @Test
    void readsDefaultProfile() {
        Profile p = profileService.get();
        assertThat(p.getId()).isEqualTo(1);
        assertThat(p.getWorkDaysPerMonth()).isEqualTo(22);
    }

    @Test
    void notConfiguredWhileSalaryIsZero() {
        // 測試資料庫裡預設月薪是 0，所以還算不出分薪
        assertThat(profileService.payRate().isConfigured()).isFalse();
    }

    @Test
    void payRateUsesSavedSalary() {
        Profile p = profileService.get();
        p.setMonthlySalary(new BigDecimal("42000"));
        p.setWorkStartTime(LocalTime.of(8, 30));   // finance_goal 預設是 09:00–17:00，這裡改成 08:30
        p.setWorkEndTime(LocalTime.of(17, 0));
        p.setBreakMinutes(75);                     // 08:30–17:00 扣 75 分鐘 = 7.25 小時
        profileRepository.save(p);

        PayRate rate = profileService.payRate();
        assertThat(rate.isConfigured()).isTrue();
        assertThat(rate.perHour()).isEqualByComparingTo("263.322884");
    }

    @Test
    void updateSavesFormValues() {
        ProfileForm form = ProfileService.toForm(profileService.get());   // 先拿目前的設定
        form.setMonthlySalary(new BigDecimal("52800"));
        form.setWorkStartTime(LocalTime.of(9, 0));
        form.setWorkEndTime(LocalTime.of(18, 0));
        form.setBreakMinutes(60);

        profileService.update(form);

        Profile saved = profileService.get();
        assertThat(saved.getMonthlySalary()).isEqualByComparingTo("52800");
        assertThat(saved.getBreakMinutes()).isEqualTo(60);
        assertThat(profileService.payRate().perMinute()).isEqualByComparingTo("5");
    }
}
