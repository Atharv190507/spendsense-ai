package com.spendsense.finance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);

    @Query("""
            SELECT COALESCE(SUM(e.amount), 0)
            FROM Expense e
            WHERE e.userId = :userId
              AND e.category.id = :categoryId
              AND e.expenseDate BETWEEN :from AND :to
            """)
    BigDecimal sumByUserAndCategoryBetween(
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
            SELECT COALESCE(SUM(e.amount), 0)
            FROM Expense e
            WHERE e.userId = :userId
              AND e.expenseDate BETWEEN :from AND :to
            """)
    BigDecimal sumByUserBetween(
            @Param("userId") Long userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
            SELECT e.category.id AS categoryId,
                   e.category.name AS categoryName,
                   e.category.color AS categoryColor,
                   SUM(e.amount) AS total
            FROM Expense e
            WHERE e.userId = :userId
              AND e.expenseDate BETWEEN :from AND :to
            GROUP BY e.category.id, e.category.name, e.category.color
            ORDER BY SUM(e.amount) DESC
            """)
    List<CategoryTotalRow> sumByCategoryBetween(
            @Param("userId") Long userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
            SELECT e.merchant AS merchant, SUM(e.amount) AS total, COUNT(e.id) AS txCount
            FROM Expense e
            WHERE e.userId = :userId
              AND e.expenseDate BETWEEN :from AND :to
              AND e.merchant IS NOT NULL
              AND e.merchant <> ''
            GROUP BY e.merchant
            ORDER BY SUM(e.amount) DESC
            """)
    List<MerchantTotalRow> topMerchantsBetween(
            @Param("userId") Long userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
            SELECT e.merchant AS merchant, SUM(e.amount) AS total, COUNT(e.id) AS txCount
            FROM Expense e
            WHERE e.userId = :userId
              AND e.category.id = :categoryId
              AND e.expenseDate BETWEEN :from AND :to
              AND e.merchant IS NOT NULL
              AND e.merchant <> ''
            GROUP BY e.merchant
            ORDER BY SUM(e.amount) DESC
            """)
    List<MerchantTotalRow> topMerchantsByCategoryBetween(
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    interface CategoryTotalRow {
        Long getCategoryId();
        String getCategoryName();
        String getCategoryColor();
        BigDecimal getTotal();
    }

    interface MerchantTotalRow {
        String getMerchant();
        BigDecimal getTotal();
        Long getTxCount();
    }
}
