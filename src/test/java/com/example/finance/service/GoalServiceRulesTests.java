package com.example.finance.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** 目標頁上「約需 x 年 x 個月」和金額的文字格式 */
class GoalServiceRulesTests {

    @Test
    void durationText() {
        assertThat(GoalService.duration(5)).isEqualTo("5 個月");
        assertThat(GoalService.duration(24)).isEqualTo("2 年");
        assertThat(GoalService.duration(41)).isEqualTo("3 年 5 個月");
    }

    @Test
    void moneyText() {
        assertThat(GoalService.money(1_234_567.4)).isEqualTo("$1,234,567");
        assertThat(GoalService.money(0)).isEqualTo("$0");
        assertThat(GoalService.money(-2_500)).isEqualTo("−$2,500");
    }
}
