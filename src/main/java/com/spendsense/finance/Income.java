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
import java.time.LocalDate;

@Entity
@Table(name = "incomes")
public class Income extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = MoneyUtils.CURRENCY_INR;

    @Column(name = "source_name", length = 120)
    private String sourceName;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "income_date", nullable = false)
    private LocalDate incomeDate;

    protected Income() {}

    public Income(Long userId, Category category, BigDecimal amount, String sourceName, String note, LocalDate incomeDate) {
        this.userId = userId;
        this.category = category;
        this.amount = MoneyUtils.normalize(amount);
        this.currency = MoneyUtils.CURRENCY_INR;
        this.sourceName = trimOrNull(sourceName);
        this.note = trimOrNull(note);
        this.incomeDate = incomeDate;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Category getCategory() { return category; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getSourceName() { return sourceName; }
    public String getNote() { return note; }
    public LocalDate getIncomeDate() { return incomeDate; }

    public void update(Category category, BigDecimal amount, String sourceName, String note, LocalDate incomeDate) {
        this.category = category;
        this.amount = MoneyUtils.normalize(amount);
        this.sourceName = trimOrNull(sourceName);
        this.note = trimOrNull(note);
        this.incomeDate = incomeDate;
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
