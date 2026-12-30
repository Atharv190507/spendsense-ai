package com.spendsense.finance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetAlertRepository extends JpaRepository<BudgetAlert, Long> {
    boolean existsByBudgetIdAndThreshold(Long budgetId, BudgetThreshold threshold);
    List<BudgetAlert> findAllByUserIdAndPeriodOrderByTriggeredAtDesc(Long userId, String period);
    Optional<BudgetAlert> findByIdAndUserId(Long id, Long userId);
}
