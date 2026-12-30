package com.spendsense.finance;

import com.spendsense.common.MoneyUtils;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;

@Service
public class BudgetAlertService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal EIGHTY = new BigDecimal("80");

    private final BudgetRepository budgetRepository;
    private final BudgetAlertRepository budgetAlertRepository;
    private final ExpenseRepository expenseRepository;

    public BudgetAlertService(
            BudgetRepository budgetRepository,
            BudgetAlertRepository budgetAlertRepository,
            ExpenseRepository expenseRepository) {
        this.budgetRepository = budgetRepository;
        this.budgetAlertRepository = budgetAlertRepository;
        this.expenseRepository = expenseRepository;
    }

    @EventListener
    @Transactional
    public void onExpenseChanged(ExpenseChangedEvent event) {
        evaluate(event.userId(), event.categoryId(), event.period());
    }

    @Transactional
    public void evaluate(Long userId, Long categoryId, YearMonth period) {
        budgetRepository.findByUserIdAndCategoryIdAndPeriod(userId, categoryId, period.toString())
                .ifPresent(budget -> evaluateBudget(budget, period));
    }

    @Transactional
    public void evaluateBudget(Budget budget, YearMonth period) {
        BigDecimal spent = MoneyUtils.safeZero(expenseRepository.sumByUserAndCategoryBetween(
                budget.getUserId(), budget.getCategory().getId(), period.atDay(1), period.atEndOfMonth()));
        BigDecimal pct = spent.multiply(HUNDRED).divide(budget.getLimitAmount(), MoneyUtils.SCALE, MoneyUtils.ROUNDING);

        if (pct.compareTo(EIGHTY) >= 0) {
            createIfAbsent(budget, BudgetThreshold.WARN_80, spent);
        }
        if (pct.compareTo(HUNDRED) >= 0) {
            createIfAbsent(budget, BudgetThreshold.EXCEEDED_100, spent);
        }
    }

    private void createIfAbsent(Budget budget, BudgetThreshold threshold, BigDecimal actualAmount) {
        if (!budgetAlertRepository.existsByBudgetIdAndThreshold(budget.getId(), threshold)) {
            budgetAlertRepository.save(new BudgetAlert(
                    budget.getId(),
                    budget.getUserId(),
                    budget.getPeriod(),
                    threshold,
                    actualAmount,
                    budget.getLimitAmount()
            ));
        }
    }
}
