package com.spendsense.finance;

import com.spendsense.common.ApiException;
import com.spendsense.finance.CategoryDtos.CategoryRequest;
import com.spendsense.finance.CategoryDtos.CategoryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final BudgetRepository budgetRepository;

    public CategoryService(
            CategoryRepository categoryRepository,
            ExpenseRepository expenseRepository,
            IncomeRepository incomeRepository,
            BudgetRepository budgetRepository) {
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.incomeRepository = incomeRepository;
        this.budgetRepository = budgetRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listForUser(Long userId) {
        return categoryRepository.findAllByUserIdOrderByNameAsc(userId)
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Category requireOwned(Long userId, Long categoryId) {
        return categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> ApiException.notFound("Category not found"));
    }

    @Transactional(readOnly = true)
    public Optional<Category> findByNameForUser(Long userId, String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return categoryRepository.findByUserIdAndNameIgnoreCase(userId, name.trim());
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw ApiException.conflict("Category '" + name + "' already exists");
        }
        Category saved = categoryRepository.save(new Category(userId, name, request.color(), request.icon(), false));
        return CategoryResponse.from(saved);
    }

    @Transactional
    public CategoryResponse update(Long userId, Long id, CategoryRequest request) {
        Category category = requireOwned(userId, id);
        String name = request.name().trim();
        if (categoryRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, id)) {
            throw ApiException.conflict("Category '" + name + "' already exists");
        }
        category.update(name, request.color(), request.icon());
        return CategoryResponse.from(category);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Category category = requireOwned(userId, id);
        boolean inUse = expenseRepository.existsByUserIdAndCategoryId(userId, id)
                || incomeRepository.existsByUserIdAndCategoryId(userId, id)
                || budgetRepository.existsByUserIdAndCategoryId(userId, id);
        if (inUse) {
            throw ApiException.conflict("Cannot delete category '" + category.getName()
                    + "' because it is used by existing transactions or budgets");
        }
        categoryRepository.delete(category);
    }
}
