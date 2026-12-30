package com.spendsense.finance;

import com.spendsense.common.ApiException;
import com.spendsense.common.MoneyUtils;
import com.spendsense.common.PageResponse;
import com.spendsense.finance.ExpenseDtos.ExpenseRequest;
import com.spendsense.finance.ExpenseDtos.ExpenseResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryService categoryService;
    private final ApplicationEventPublisher eventPublisher;

    public ExpenseService(
            ExpenseRepository expenseRepository,
            CategoryService categoryService,
            ApplicationEventPublisher eventPublisher) {
        this.expenseRepository = expenseRepository;
        this.categoryService = categoryService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> list(
            Long userId,
            LocalDate from,
            LocalDate to,
            Long categoryId,
            String merchant,
            String query,
            int page,
            int size) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Order.desc("expenseDate"), Sort.Order.desc("id"))
        );
        Page<ExpenseResponse> result = expenseRepository
                .findAll(ExpenseSpecifications.forUserWithFilters(userId, from, to, categoryId, merchant, query), pageable)
                .map(ExpenseResponse::from);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public ExpenseResponse getById(Long userId, Long id) {
        Expense expense = expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Expense not found"));
        return ExpenseResponse.from(expense);
    }

    @Transactional
    public ExpenseResponse create(Long userId, ExpenseRequest request) {
        validateAmountAndDate(request.amount(), request.expenseDate());
        Category category = categoryService.requireOwned(userId, request.categoryId());
        Expense saved = expenseRepository.save(new Expense(
                userId,
                category,
                request.amount(),
                request.merchant(),
                request.note(),
                request.expenseDate(),
                request.source(),
                normalizeTags(request.tags())
        ));
        eventPublisher.publishEvent(new ExpenseChangedEvent(userId, category.getId(), YearMonth.from(saved.getExpenseDate())));
        return ExpenseResponse.from(saved);
    }

    @Transactional
    public ExpenseResponse update(Long userId, Long id, ExpenseRequest request) {
        validateAmountAndDate(request.amount(), request.expenseDate());
        Expense existing = expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Expense not found"));
        Long oldCategoryId = existing.getCategory().getId();
        YearMonth oldPeriod = YearMonth.from(existing.getExpenseDate());

        Category newCategory = categoryService.requireOwned(userId, request.categoryId());
        existing.update(
                newCategory,
                request.amount(),
                request.merchant(),
                request.note(),
                request.expenseDate(),
                normalizeTags(request.tags())
        );

        YearMonth newPeriod = YearMonth.from(existing.getExpenseDate());
        eventPublisher.publishEvent(new ExpenseChangedEvent(userId, newCategory.getId(), newPeriod));
        if (!Objects.equals(oldCategoryId, newCategory.getId()) || !oldPeriod.equals(newPeriod)) {
            eventPublisher.publishEvent(new ExpenseChangedEvent(userId, oldCategoryId, oldPeriod));
        }
        return ExpenseResponse.from(existing);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Expense existing = expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Expense not found"));
        Long categoryId = existing.getCategory().getId();
        YearMonth period = YearMonth.from(existing.getExpenseDate());
        expenseRepository.delete(existing);
        eventPublisher.publishEvent(new ExpenseChangedEvent(userId, categoryId, period));
    }

    private void validateAmountAndDate(BigDecimal amount, LocalDate date) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.unprocessable("Amount must be greater than 0");
        }
        if (date == null || date.isAfter(MoneyUtils.todayIst().plusDays(1))) {
            throw ApiException.unprocessable("Date cannot be more than 1 day in the future");
        }
    }

    private Set<String> normalizeTags(Set<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return new LinkedHashSet<>();
        }
        return tags.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(t -> !t.isEmpty())
                .map(t -> t.length() > 40 ? t.substring(0, 40) : t)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
