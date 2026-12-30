package com.spendsense.finance;

import java.time.YearMonth;

public record ExpenseChangedEvent(Long userId, Long categoryId, YearMonth period) {}
