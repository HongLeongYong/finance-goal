package com.example.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.finance.model.Account;
import com.example.finance.model.Category;
import com.example.finance.model.EntryType;
import com.example.finance.repository.AccountRepository;
import com.example.finance.repository.CategoryRepository;
import com.example.finance.repository.GoalRepository;
import com.example.finance.repository.LedgerEntryRepository;
import com.example.finance.repository.NetWorthSnapshotRepository;
import com.example.finance.repository.TimeDepositRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** 用 MockMvc 走過每一頁和主要流程（H2 記憶體資料庫，每個測試結束自動 rollback） */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class WebFlowTests {

    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired CategoryRepository categories;
    @Autowired LedgerEntryRepository entries;
    @Autowired TimeDepositRepository deposits;
    @Autowired NetWorthSnapshotRepository snapshots;
    @Autowired GoalRepository goals;

    private Category firstCategory(EntryType type) {
        return categories.findByTypeOrderBySortOrderAscIdAsc(type).getFirst();
    }

    @Test
    void allPagesRender() throws Exception {
        for (String url : new String[] {"/", "/ledger", "/ledger/report", "/assets", "/settings", "/goals", "/ledger?month=2025-01"}) {
            mvc.perform(get(url)).andExpect(status().isOk());
        }
    }

    @Test
    void settingSalaryShowsPerMinute() throws Exception {
        mvc.perform(post("/settings/profile")
                        .param("monthlySalary", "52800").param("workDaysPerMonth", "22")
                        .param("workStartTime", "09:00").param("workEndTime", "18:00")
                        .param("breakStartTime", "12:00").param("breakEndTime", "13:00"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("$5.00")))   // 分薪
                .andExpect(content().string(containsString("earn-today")))
                .andExpect(content().string(containsString("data-break-start=\"12:00\"")));
    }

    @Test
    void rejectsLunchBreakOutsideWorkHours() throws Exception {
        mvc.perform(post("/settings/profile")
                        .param("monthlySalary", "42000").param("workDaysPerMonth", "22")
                        .param("workStartTime", "08:30").param("workEndTime", "17:00")
                        .param("breakStartTime", "18:00").param("breakEndTime", "19:00"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("午休要同時填開始和結束")));
    }

    @Test
    void entriesAdjustAccountBalanceAndCanBeEditedAndDeleted() throws Exception {
        mvc.perform(post("/assets/accounts").param("name", "測試活存").param("type", "BANK").param("balance", "10000"))
                .andExpect(status().is3xxRedirection());
        Account acc = accounts.findByArchivedFalseOrderByTypeAscIdAsc().getFirst();
        Long food = firstCategory(EntryType.EXPENSE).getId();
        String today = LocalDate.now().toString();

        mvc.perform(post("/ledger").param("entryDate", today).param("type", "EXPENSE").param("amount", "250")
                        .param("categoryId", food.toString()).param("accountId", acc.getId().toString()).param("note", "午餐"))
                .andExpect(status().is3xxRedirection());
        assertThat(accounts.findById(acc.getId()).orElseThrow().getBalance()).isEqualByComparingTo("9750");

        Long entryId = entries.findAll().getFirst().getId();
        mvc.perform(post("/ledger/" + entryId).param("entryDate", today).param("type", "EXPENSE").param("amount", "100")
                        .param("categoryId", food.toString()).param("accountId", acc.getId().toString()))
                .andExpect(status().is3xxRedirection());
        assertThat(accounts.findById(acc.getId()).orElseThrow().getBalance()).isEqualByComparingTo("9900");

        mvc.perform(get("/ledger")).andExpect(content().string(containsString("−$100")));
        mvc.perform(get("/ledger/report")).andExpect(status().isOk());

        mvc.perform(post("/ledger/" + entryId + "/delete")).andExpect(status().is3xxRedirection());
        assertThat(accounts.findById(acc.getId()).orElseThrow().getBalance()).isEqualByComparingTo("10000");
        assertThat(snapshots.findAll()).isNotEmpty();
    }

    @Test
    void creditCardExpenseIncreasesDebt() throws Exception {
        mvc.perform(post("/assets/accounts").param("name", "信用卡").param("type", "LIABILITY").param("balance", "0"));
        Account card = accounts.findByArchivedFalseOrderByTypeAscIdAsc().getFirst();
        mvc.perform(post("/ledger").param("entryDate", LocalDate.now().toString()).param("type", "EXPENSE")
                .param("amount", "3000").param("categoryId", firstCategory(EntryType.EXPENSE).getId().toString())
                .param("accountId", card.getId().toString()));
        assertThat(accounts.findById(card.getId()).orElseThrow().getBalance()).isEqualByComparingTo("3000");
    }

    @Test
    void rejectsCategoryOfWrongType() throws Exception {
        mvc.perform(post("/ledger").param("entryDate", LocalDate.now().toString()).param("type", "EXPENSE")
                .param("amount", "100").param("categoryId", firstCategory(EntryType.INCOME).getId().toString()))
                .andExpect(status().is3xxRedirection());
        assertThat(entries.count()).isZero();
    }

    @Test
    void depositIsCountedInNetWorth() throws Exception {
        mvc.perform(post("/assets/deposits").param("bank", "台灣銀行").param("principal", "500000")
                        .param("annualRate", "1.7").param("startDate", LocalDate.now().toString())
                        .param("termMonths", "12").param("rateType", "FIXED").param("payout", "MONTHLY")
                        .param("maturityAction", "AUTO_RENEW"))
                .andExpect(status().is3xxRedirection());
        assertThat(deposits.count()).isEqualTo(1);
        mvc.perform(get("/assets"))
                .andExpect(content().string(containsString("台灣銀行")))
                .andExpect(content().string(containsString("$708")))   // 500,000 × 1.7% ÷ 12 = 708.33
                .andExpect(content().string(containsString("$500,000")));

        Long id = deposits.findAll().getFirst().getId();
        mvc.perform(post("/assets/deposits/" + id + "/close")).andExpect(status().is3xxRedirection());
        assertThat(deposits.findById(id).orElseThrow().isClosed()).isTrue();
    }

    @Test
    void cannotDeleteCategoryInUse() throws Exception {
        Category food = firstCategory(EntryType.EXPENSE);
        mvc.perform(post("/ledger").param("entryDate", LocalDate.now().toString()).param("type", "EXPENSE")
                .param("amount", "80").param("categoryId", food.getId().toString()));
        mvc.perform(post("/settings/categories/" + food.getId() + "/delete")).andExpect(status().is3xxRedirection());
        assertThat(categories.existsById(food.getId())).isTrue();

        mvc.perform(post("/settings/categories").param("type", "EXPENSE").param("icon", "🐶").param("name", "寵物"))
                .andExpect(status().is3xxRedirection());
        assertThat(categories.existsByTypeAndName(EntryType.EXPENSE, "寵物")).isTrue();
    }

    // ===== 目標試算：全部手動輸入，只算「存到目標需要幾年」=====

    @Test
    void goalCalculatesTimeToTarget() throws Exception {
        // 目標 100 萬、本金 10 萬、每月存 2 萬、年報酬 5%
        mvc.perform(post("/goals").param("name", "買房頭期款").param("targetAmount", "1000000")
                        .param("principalOverride", "100000").param("monthlySavingOverride", "20000")
                        .param("annualReturnOverride", "5"))
                .andExpect(status().is3xxRedirection());

        var g = goals.findAll().getFirst();
        assertThat(g.getMode().name()).isEqualTo("TIME_TO_TARGET");   // 一律存成「存到目標需要幾年」
        assertThat(g.getPrincipalMode().name()).isEqualTo("MANUAL");

        mvc.perform(get("/goals/" + g.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("約需 3 年 5 個月")))
                .andExpect(content().string(containsString("目前進度 10%")));
        mvc.perform(get("/goals")).andExpect(content().string(containsString("買房頭期款")));
        mvc.perform(get("/")).andExpect(content().string(containsString("目標進度")));
    }

    @Test
    void targetAmountIsRequired() throws Exception {
        mvc.perform(post("/goals").param("name", "沒填金額"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("請填目標金額")));
        assertThat(goals.count()).isZero();
    }

    @Test
    void blankAssumptionsCountAsZero() throws Exception {
        // 只填目標金額：本金、每月可存都當 0 → 永遠達不到，提示要填每月存入
        mvc.perform(post("/goals").param("name", "日本旅遊").param("targetAmount", "60000"))
                .andExpect(status().is3xxRedirection());
        Long id = goals.findAll().getFirst().getId();
        mvc.perform(get("/goals/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("100 年內達不到")))
                .andExpect(content().string(containsString("請輸入大於 0 的每月存入金額")));

        // 本金已經超過目標 → 已經達成
        mvc.perform(post("/goals").param("name", "緊急預備金").param("targetAmount", "160000")
                .param("principalOverride", "180000"));
        Long reachedId = goals.findAll().stream().filter(x -> x.getName().equals("緊急預備金")).findFirst().orElseThrow().getId();
        mvc.perform(get("/goals/" + reachedId))
                .andExpect(content().string(containsString("已經達成了")));
    }

    @Test
    void goalCanBeEditedAndDeleted() throws Exception {
        mvc.perform(post("/goals").param("name", "買車").param("targetAmount", "300000")
                .param("monthlySavingOverride", "10000"));
        Long id = goals.findAll().getFirst().getId();

        mvc.perform(get("/goals/" + id + "/edit")).andExpect(status().isOk());
        mvc.perform(post("/goals/" + id).param("name", "買車").param("targetAmount", "500000")
                        .param("monthlySavingOverride", "10000"))
                .andExpect(status().is3xxRedirection());
        assertThat(goals.findById(id).orElseThrow().getTargetAmount()).isEqualByComparingTo("500000");

        mvc.perform(post("/goals/" + id + "/delete")).andExpect(status().is3xxRedirection());
        assertThat(goals.count()).isZero();
    }
}
