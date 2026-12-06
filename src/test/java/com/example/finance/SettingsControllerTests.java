package com.example.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.finance.model.Profile;
import com.example.finance.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** 模擬瀏覽器送出表單（不用真的開瀏覽器）。合併版：存薪資的網址是 POST /settings/profile */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class SettingsControllerTests {

    @Autowired MockMvc mvc;
    @Autowired ProfileService profileService;

    @Test
    void validFormIsSavedAndRedirects() throws Exception {
        mvc.perform(post("/settings/profile")
                        .param("monthlySalary", "52800")
                        .param("workDaysPerMonth", "22")
                        .param("workStartTime", "09:00")
                        .param("workEndTime", "18:00")
                        .param("breakMinutes", "60"))
                .andExpect(status().is3xxRedirection())        // 存檔成功會轉址
                .andExpect(redirectedUrl("/settings"))
                .andExpect(flash().attribute("message", "已更新薪資與上下班時間"));

        Profile saved = profileService.get();
        assertThat(saved.getMonthlySalary()).isEqualByComparingTo("52800");
        assertThat(saved.getBreakMinutes()).isEqualTo(60);
        assertThat(profileService.payRate().perMinute()).isEqualByComparingTo("5");
    }

    @Test
    void pageShowsCurrentSettings() throws Exception {
        // 預設月薪是 0，還算不出分薪
        mvc.perform(get("/settings"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"09:00\"")))   // 表單已經填好目前的上班時間（finance_goal 預設 09:00）
                .andExpect(content().string(containsString("填好月薪後這裡會顯示")));
    }

    @Test
    void pageShowsRatesAfterSaving() throws Exception {
        mvc.perform(post("/settings/profile")
                .param("monthlySalary", "52800")
                .param("workDaysPerMonth", "22")
                .param("workStartTime", "09:00")
                .param("workEndTime", "18:00")
                .param("breakMinutes", "60"));

        mvc.perform(get("/settings"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("$300.0")))         // 時薪（finance_goal 顯示 1 位小數）
                .andExpect(content().string(containsString("工作 30 分鐘")));   // 150 元的咖啡
    }

    @Test
    void invalidFormShowsErrorAndIsNotSaved() throws Exception {
        mvc.perform(post("/settings/profile")
                        .param("monthlySalary", "52800")
                        .param("workDaysPerMonth", "22")
                        .param("workStartTime", "09:00")
                        .param("workEndTime", "08:00")              // 下班比上班早
                        .param("breakMinutes", "60"))
                .andExpect(status().isOk())                          // 沒有轉址，回到同一頁
                .andExpect(content().string(containsString("下班時間要晚於上班時間")))
                .andExpect(content().string(containsString("value=\"52800\"")));   // 剛填的值還在

        // 資料庫沒有被改：月薪還是預設的 0
        assertThat(profileService.get().getMonthlySalary()).isEqualByComparingTo("0");
    }
}
