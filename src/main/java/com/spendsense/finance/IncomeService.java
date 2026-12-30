package com.spendsense.finance;

import com.spendsense.common.ApiException;
import com.spendsense.common.MoneyUtils;
import com.spendsense.common.PageResponse;
import com.spendsense.finance.IncomeDtos.IncomeRequest;
import com.spendsense.finance.IncomeDtos.IncomeResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class IncomeService {

    private final IncomeRepository incomeRepository;
    private final CategoryService categoryService;

    public IncomeService(IncomeRepository incomeRepository, CategoryService categoryService) {
        this.incomeRepository = incomeRepository;
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public PageResponse<IncomeResponse> list(
            Long userId,
            LocalDate from,
            LocalDate to,
            Long categoryId,
            String sourceName,
            String query,
            int page,
            int size) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Order.desc("incomeDate"), Sort.Order.desc("id"))
        );
        Page<IncomeResponse> result = incomeRepository
                .findAll(IncomeSpecifications.forUserWithFilters(userId, from, to, categoryId, sourceName, query), pageable)
                .map(IncomeResponse::from);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public IncomeResponse getById(Long userId, Long id) {
        Income income = incomeRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Income record not found"));
        return IncomeResponse.from(income);
    }

    @Transactional
    public IncomeResponse create(Long userId, IncomeRequest request) {
        validateAmountAndDate(request.amount(), request.incomeDate());
        Category category = request.categoryId() != null
                ? categoryService.requireOwned(userId, request.categoryId())
                : null;
        Income saved = incomeRepository.save(new Income(
                userId, category, request.amount(), request.sourceName(), request.note(), request.incomeDate()));
        return IncomeResponse.from(saved);
    }

    @Transactional
    public IncomeResponse update(Long userId, Long id, IncomeRequest request) {
        validateAmountAndDate(request.amount(), request.incomeDate());
        Income existing = incomeRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Income record not found"));
        Category category = request.categoryId() != null
                ? categoryService.requireOwned(userId, request.categoryId())
                : null;
        existing.update(category, request.amount(), request.sourceName(), request.note(), request.incomeDate());
        return IncomeResponse.from(existing);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Income existing = incomeRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Income record not found"));
        incomeRepository.delete(existing);
    }

    private void validateAmountAndDate(BigDecimal amount, LocalDate date) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.unprocessable("Amount must be greater than 0");
        }
        if (date == null || date.isAfter(MoneyUtils.todayIst().plusDays(1))) {
            throw ApiException.unprocessable("Date cannot be more than 1 day in the future");
        }
    }
}
