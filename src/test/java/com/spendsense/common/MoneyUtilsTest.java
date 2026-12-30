package com.spendsense.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyUtilsTest {

    @Test
    void normalizesScaleAndRoundsHalfUp() {
        assertThat(MoneyUtils.normalize(new BigDecimal("100"))).isEqualByComparingTo("100.00");
        assertThat(MoneyUtils.normalize(new BigDecimal("12.345")).toPlainString()).isEqualTo("12.35");
        assertThat(MoneyUtils.safeZero(null).toPlainString()).isEqualTo("0.00");
    }

    @Test
    void rejectsNullAmount() {
        assertThatThrownBy(() -> MoneyUtils.normalize(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsInvalidPeriodFormat() {
        assertThatThrownBy(() -> MoneyUtils.parsePeriodOrCurrent("2026/01"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("YYYY-MM");
    }
}
