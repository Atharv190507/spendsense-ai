package com.spendsense.finance;

import com.spendsense.common.ApiException;
import com.spendsense.common.MoneyUtils;
import com.spendsense.finance.BudgetDtos.BudgetAlertResponse;
import com.spendsense.finance.BudgetDtos.BudgetStatusResponse;
import com.spendsense.finance.BudgetDtos.BudgetUpsertRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BudgetService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal EIGHTY = new BigDecimal("80");

    private final BudgetRepository budgetRepository;
    private final BudgetAlertRepository budgetAlertRepository;
    private final BudgetAlertService budgetAlertService;
    private final ExpenseRepository expenseRepository;
    private final CategoryService categoryService;

    public BudgetService(
            BudgetRepository budgetRepository,
            BudgetAlertRepository budgetAlertRepository,
            BudgetAlertService budgetAlertService,
            ExpenseRepository expenseRepository,
            CategoryService categoryService) {
        this.budgetRepository = budgetRepository;
        this.budgetAlertRepository = budgetAlertRepository;
        this.budgetAlertService = budgetAlertService;
        this.expenseRepository = expenseRepository;
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public List<BudgetStatusResponse> getBudgetStatuses(Long userId, YearMonth period) {
        List<Budget> budgets = budgetRepository.findAllByUserIdAndPeriodOrderByCategoryNameAsc(userId, period.toString());
        return budgets.stream().map(b -> toStatus(b, period)).toList();
    }

    @Transactional
    public BudgetStatusResponse upsert(Long userId, Long categoryId, BudgetUpsertRequest request) {
        if (request.limitAmount() == null || request.limitAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.unprocessable("Budget limit must be greater than 0");
        }
        YearMonth period = MoneyUtils.parsePeriodOrCurrent(request.period());
        Category category = categoryService.requireOwned(userId, categoryId);
        Budget budget = budgetRepository
                .findByUserIdAndCategoryIdAndPeriod(userId, categoryId, period.toString())
                .map(existing -> {
                    existing.updateLimit(request.limitAmount());
                    return existing;
                })
                .orElseGet(() -> budgetRepository.save(
                        new Budget(userId, category, period.toString(), request.limitAmount())));
        budgetAlertService.evaluateBudget(budget, period);
        return toStatus(budget, period);
    }

    @Transactional(readOnly = true)
    public List<BudgetAlertResponse> listAlerts(Long userId, YearMonth period) {
        Map<Long, String> categoryByBudgetId = budgetRepository
                .findAllByUserIdAndPeriodOrderByCategoryNameAsc(userId, period.toString())
                .stream()
                .collect(Collectors.toMap(Budget::getId, b -> b.getCategory().getName()));
        return budgetAlertRepository.findAllByUserIdAndPeriodOrderByTriggeredAtDesc(userId, period.toString())
                .stream()
                .map(a -> new BudgetAlertResponse(
                        a.getId(),
                        a.getBudgetId(),
                        categoryByBudgetId.getOrDefault(a.getBudgetId(), "Unknown"),
                        a.getPeriod(),
                        a.getThreshold(),
                        a.getActualAmount(),
                        a.getLimitAmount(),
                        a.getTriggeredAt(),
                        a.isAcknowledged()
                ))
                .toList();
    }

    @Transactional
    public void acknowledgeAlert(Long userId, Long alertId) {
        BudgetAlert alert = budgetAlertRepository.findByIdAndUserId(alertId, userId)
                .orElseThrow(() -> ApiException.notFound("Budget alert not found"));
        alert.acknowledge();
    }

    private BudgetStatusResponse toStatus(Budget b, YearMonth period) {
        BigDecimal spent = MoneyUtils.safeZero(expenseRepository.sumByUserAndCategoryBetween(
                b.getUserId(), b.getCategory().getId(), period.atDay(1), period.atEndOfMonth()));
        BigDecimal limit = MoneyUtils.normalize(b.getLimitAmount());
        BigDecimal remaining = limit.subtract(spent);
        BigDecimal pct = spent.multiply(HUNDRED).divide(limit, MoneyUtils.SCALE, MoneyUtils.ROUNDING);
        String status = pct.compareTo(HUNDRED) >= 0 ? "EXCEEDED_100"
                : pct.compareTo(EIGHTY) >= 0 ? "WARN_80" : "OK";
        return new BudgetStatusResponse(
                b.getId(),
                b.getCategory().getId(),
                b.getCategory().getName(),
                b.getCategory().getColor(),
                b.getPeriod(),
                limit,
                spent,
                remaining,
                pct,
                status
        );
    }
}
