package com.spendsense.finance;

import com.spendsense.common.AuditableEntity;
import com.spendsense.common.MoneyUtils;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "budgets")
public class Budget extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 7)
    private String period;

    @Column(name = "limit_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal limitAmount;

    protected Budget() {}

    public Budget(Long userId, Category category, String period, BigDecimal limitAmount) {
        this.userId = userId;
        this.category = category;
        this.period = period;
        this.limitAmount = MoneyUtils.normalize(limitAmount);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Category getCategory() { return category; }
    public String getPeriod() { return period; }
    public BigDecimal getLimitAmount() { return limitAmount; }

    public void updateLimit(BigDecimal limitAmount) {
        this.limitAmount = MoneyUtils.normalize(limitAmount);
    }
}
