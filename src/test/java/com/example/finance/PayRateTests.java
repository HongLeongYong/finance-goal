package com.example.finance;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.finance.service.PayRate;
import java.math.BigDecimal;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class PayRateTests {

    // 月薪 52,800、22 天、09:00–18:00、午休 60 分鐘
    // → 每天 480 分鐘（8 小時）→ 每月 176 小時 → 時薪 300 → 分薪 5
    private final PayRate rate = new PayRate(new BigDecimal("52800"), 22,
            LocalTime.of(9, 0), LocalTime.of(18, 0), 60);

    @Test
    void calculatesRates() {
        assertThat(rate.workMinutesPerDay()).isEqualTo(480);
        assertThat(rate.hoursPerMonth()).isEqualByComparingTo("176");
        assertThat(rate.perHour()).isEqualByComparingTo("300");
        assertThat(rate.perMinute()).isEqualByComparingTo("5");
        // 合併時補上：首頁和記帳頁用的秒薪、每天工時
        assertThat(rate.perSecond()).isEqualByComparingTo("0.083333");
        assertThat(rate.workHoursPerDay()).isEqualByComparingTo("8");
    }

    @Test
    void describesAmountAsWorkTime() {
        assertThat(rate.describe(new BigDecimal("2"))).isEqualTo("工作不到 1 分鐘");
        assertThat(rate.describe(new BigDecimal("150"))).isEqualTo("工作 30 分鐘");
        assertThat(rate.describe(new BigDecimal("300"))).isEqualTo("工作 1 小時");
        assertThat(rate.describe(new BigDecimal("625"))).isEqualTo("工作 2 小時 5 分");
        // 合併時補上：2 天以上用天數，9,600 = 32 小時 = 4 天
        assertThat(rate.describe(new BigDecimal("9600"))).isEqualTo("工作 4 天");
        assertThat(rate.describe(150L)).isEqualTo("工作 30 分鐘");
    }

    @Test
    void notConfiguredWhenSalaryIsZero() {
        PayRate empty = new PayRate(BigDecimal.ZERO, 22,
                LocalTime.of(8, 30), LocalTime.of(17, 0), 0);
        assertThat(empty.isConfigured()).isFalse();
        assertThat(empty.perHour()).isEqualByComparingTo("0");
        assertThat(empty.workMinutes(new BigDecimal("100"))).isEqualTo(-1);
        assertThat(empty.describe(new BigDecimal("100"))).isEmpty();
    }

    @Test
    void breakMinutesAreExcluded() {
        // 08:30–17:00 是 510 分鐘，扣午休 75 分鐘 = 435 分鐘（7.25 小時）
        // 每月 22 × 7.25 = 159.5 小時；42,000 ÷ 159.5 = 263.322884 / 小時
        PayRate mine = new PayRate(new BigDecimal("42000"), 22,
                LocalTime.of(8, 30), LocalTime.of(17, 0), 75);
        assertThat(mine.workMinutesPerDay()).isEqualTo(435);
        assertThat(mine.hoursPerMonth()).isEqualByComparingTo("159.5");
        assertThat(mine.perHour()).isEqualByComparingTo("263.322884");
        assertThat(mine.perMinute()).isEqualByComparingTo("4.388715");
    }
}
