package com.spendsense.finance;

import com.spendsense.common.AuditableEntity;
import com.spendsense.common.MoneyUtils;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "expenses")
public class Expense extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = MoneyUtils.CURRENCY_INR;

    @Column(length = 120)
    private String merchant;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ExpenseSource source = ExpenseSource.MANUAL;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "expense_tags", joinColumns = @JoinColumn(name = "expense_id"))
    @Column(name = "tag", length = 40)
    private Set<String> tags = new LinkedHashSet<>();

    protected Expense() {}

    public Expense(
            Long userId,
            Category category,
            BigDecimal amount,
            String merchant,
            String note,
            LocalDate expenseDate,
            ExpenseSource source,
            Set<String> tags) {
        this.userId = userId;
        this.category = category;
        this.amount = MoneyUtils.normalize(amount);
        this.currency = MoneyUtils.CURRENCY_INR;
        this.merchant = trimOrNull(merchant);
        this.note = trimOrNull(note);
        this.expenseDate = expenseDate;
        this.source = source == null ? ExpenseSource.MANUAL : source;
        if (tags != null) {
            this.tags = new LinkedHashSet<>(tags);
        }
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Category getCategory() { return category; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getMerchant() { return merchant; }
    public String getNote() { return note; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public ExpenseSource getSource() { return source; }
    public Set<String> getTags() { return tags; }

    public void update(
            Category category,
            BigDecimal amount,
            String merchant,
            String note,
            LocalDate expenseDate,
            Set<String> tags) {
        this.category = category;
        this.amount = MoneyUtils.normalize(amount);
        this.merchant = trimOrNull(merchant);
        this.note = trimOrNull(note);
        this.expenseDate = expenseDate;
        this.tags = tags == null ? new LinkedHashSet<>() : new LinkedHashSet<>(tags);
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
