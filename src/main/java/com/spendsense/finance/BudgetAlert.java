package com.spendsense.finance;

import com.spendsense.common.MoneyUtils;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "budget_alerts")
public class BudgetAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "budget_id", nullable = false)
    private Long budgetId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 7)
    private String period;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private BudgetThreshold threshold;

    @Column(name = "actual_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal actualAmount;

    @Column(name = "limit_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal limitAmount;

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt = Instant.now();

    @Column(nullable = false)
    private boolean acknowledged = false;

    protected BudgetAlert() {}

    public BudgetAlert(
            Long budgetId,
            Long userId,
            String period,
            BudgetThreshold threshold,
            BigDecimal actualAmount,
            BigDecimal limitAmount) {
        this.budgetId = budgetId;
        this.userId = userId;
        this.period = period;
        this.threshold = threshold;
        this.actualAmount = MoneyUtils.normalize(actualAmount);
        this.limitAmount = MoneyUtils.normalize(limitAmount);
        this.triggeredAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getBudgetId() { return budgetId; }
    public Long getUserId() { return userId; }
    public String getPeriod() { return period; }
    public BudgetThreshold getThreshold() { return threshold; }
    public BigDecimal getActualAmount() { return actualAmount; }
    public BigDecimal getLimitAmount() { return limitAmount; }
    public Instant getTriggeredAt() { return triggeredAt; }
    public boolean isAcknowledged() { return acknowledged; }

    public void acknowledge() {
        this.acknowledged = true;
    }
}
