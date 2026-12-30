package com.spendsense.finance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findAllByUserIdAndPeriodOrderByCategoryNameAsc(Long userId, String period);
    Optional<Budget> findByUserIdAndCategoryIdAndPeriod(Long userId, Long categoryId, String period);
    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);
}
