package com.spendsense.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

public final class MoneyUtils {

    public static final String CURRENCY_INR = "INR";
    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);

    private MoneyUtils() {}

    public static BigDecimal normalize(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount must not be null");
        }
        return amount.setScale(SCALE, ROUNDING);
    }

    public static BigDecimal safeZero(BigDecimal amount) {
        return amount == null ? ZERO : normalize(amount);
    }

    public static LocalDate todayIst() {
        return LocalDate.now(IST_ZONE);
    }

    public static YearMonth currentPeriodIst() {
        return YearMonth.now(IST_ZONE);
    }

    public static YearMonth parsePeriodOrCurrent(String period) {
        if (period == null || period.isBlank()) {
            return currentPeriodIst();
        }
        try {
            return YearMonth.parse(period.trim());
        } catch (RuntimeException ex) {
            throw ApiException.unprocessable("Invalid period format. Use YYYY-MM (e.g. 2026-01).");
        }
    }
}
