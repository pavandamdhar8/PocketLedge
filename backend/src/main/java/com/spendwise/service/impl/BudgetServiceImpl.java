package com.spendwise.service.impl;

import com.spendwise.dto.budget.BudgetRequest;
import com.spendwise.dto.budget.BudgetResponse;
import com.spendwise.entity.Budget;
import com.spendwise.entity.Category;
import com.spendwise.entity.User;
import com.spendwise.enums.BudgetStatus;
import com.spendwise.enums.TransactionType;
import com.spendwise.exception.BudgetNotFoundException;
import com.spendwise.exception.CategoryNotFoundException;
import com.spendwise.exception.DuplicateResourceException;
import com.spendwise.exception.InvalidOperationException;
import com.spendwise.exception.UnauthorizedResourceException;
import com.spendwise.exception.UserNotFoundException;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.repository.UserRepository;
import com.spendwise.service.BudgetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BudgetServiceImpl implements BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public BudgetResponse createBudget(Long userId, BudgetRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));
        Category category = findOwnedExpenseCategory(userId, request.getCategoryId());

        if (budgetRepository.existsByUserIdAndCategoryIdAndMonthAndYear(
                userId, category.getId(), request.getMonth(), request.getYear())) {
            throw new DuplicateResourceException(
                    "A budget for category '" + category.getName() + "' already exists for "
                            + request.getMonth() + "/" + request.getYear()
            );
        }

        Budget budget = Budget.builder()
                .user(user)
                .category(category)
                .amount(request.getAmount())
                .month(request.getMonth())
                .year(request.getYear())
                .build();

        Budget saved = budgetRepository.save(budget);
        BigDecimal spent = calculateCategorySpentForMonth(userId, category.getId(), saved.getMonth(), saved.getYear());
        return mapToResponse(saved, spent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgets(Long userId, Integer month, Integer year) {
        YearMonth targetMonth = resolveTargetMonth(month, year);
        List<Budget> budgets = budgetRepository.findByUserIdAndMonthAndYearOrderByCategoryNameAsc(
                userId, targetMonth.getMonthValue(), targetMonth.getYear()
        );

        if (budgets.isEmpty()) {
            return List.of();
        }

        LocalDate startDate = targetMonth.atDay(1);
        LocalDate endDate = targetMonth.atEndOfMonth();

        Map<Long, BigDecimal> spentByCategory = new HashMap<>();
        List<Object[]> rows = transactionRepository.findCategoryExpensesByUserIdAndDateBetween(
                userId, startDate, endDate
        );
        for (Object[] row : rows) {
            Long categoryId = ((Number) row[0]).longValue();
            BigDecimal total = (BigDecimal) row[2];
            spentByCategory.put(categoryId, total);
        }

        return budgets.stream()
                .map(budget -> {
                    BigDecimal spent = spentByCategory.getOrDefault(budget.getCategory().getId(), BigDecimal.ZERO);
                    return mapToResponse(budget, spent);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BudgetResponse getBudgetById(Long userId, Long budgetId) {
        Budget budget = findOwnedBudget(userId, budgetId);
        BigDecimal spent = calculateCategorySpentForMonth(
                userId, budget.getCategory().getId(), budget.getMonth(), budget.getYear()
        );
        return mapToResponse(budget, spent);
    }

    @Override
    @Transactional
    public BudgetResponse updateBudget(Long userId, Long budgetId, BudgetRequest request) {
        Budget budget = findOwnedBudget(userId, budgetId);
        Category category = findOwnedExpenseCategory(userId, request.getCategoryId());

        boolean keyChanged = !budget.getCategory().getId().equals(category.getId())
                || !budget.getMonth().equals(request.getMonth())
                || !budget.getYear().equals(request.getYear());

        if (keyChanged && budgetRepository.existsByUserIdAndCategoryIdAndMonthAndYear(
                userId, category.getId(), request.getMonth(), request.getYear())) {
            throw new DuplicateResourceException(
                    "A budget for category '" + category.getName() + "' already exists for "
                            + request.getMonth() + "/" + request.getYear()
            );
        }

        budget.setCategory(category);
        budget.setAmount(request.getAmount());
        budget.setMonth(request.getMonth());
        budget.setYear(request.getYear());

        Budget updated = budgetRepository.save(budget);
        BigDecimal spent = calculateCategorySpentForMonth(
                userId, category.getId(), updated.getMonth(), updated.getYear()
        );
        return mapToResponse(updated, spent);
    }

    @Override
    @Transactional
    public void deleteBudget(Long userId, Long budgetId) {
        Budget budget = findOwnedBudget(userId, budgetId);
        budgetRepository.delete(budget);
    }

    private Budget findOwnedBudget(Long userId, Long budgetId) {
        Budget budget = budgetRepository.findById(budgetId)
                .orElseThrow(() -> new BudgetNotFoundException(budgetId));
        if (!budget.getUser().getId().equals(userId)) {
            throw new UnauthorizedResourceException("You do not have permission to access this budget");
        }
        return budget;
    }

    private Category findOwnedExpenseCategory(Long userId, Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
        if (!category.getUser().getId().equals(userId)) {
            throw new UnauthorizedResourceException("You do not have permission to use this category");
        }
        if (category.getType() != TransactionType.EXPENSE) {
            throw new InvalidOperationException("Budgets can only be set for EXPENSE categories");
        }
        return category;
    }

    private BigDecimal calculateCategorySpentForMonth(Long userId, Long categoryId, int month, int year) {
        YearMonth ym = YearMonth.of(year, month);
        BigDecimal spent = transactionRepository.sumAmountByUserIdAndCategoryIdAndTypeAndDateBetween(
                userId, categoryId, TransactionType.EXPENSE, ym.atDay(1), ym.atEndOfMonth()
        );
        return spent != null ? spent : BigDecimal.ZERO;
    }

    private YearMonth resolveTargetMonth(Integer month, Integer year) {
        YearMonth current = YearMonth.now();
        int resolvedMonth = (month != null) ? month : current.getMonthValue();
        int resolvedYear = (year != null) ? year : current.getYear();
        if (resolvedMonth < 1 || resolvedMonth > 12) {
            throw new InvalidOperationException("Month must be between 1 and 12");
        }
        if (resolvedYear < 2000 || resolvedYear > 2100) {
            throw new InvalidOperationException("Year must be between 2000 and 2100");
        }
        return YearMonth.of(resolvedYear, resolvedMonth);
    }

    private BudgetResponse mapToResponse(Budget budget, BigDecimal spentAmount) {
        BigDecimal safeSpent = spentAmount != null ? spentAmount : BigDecimal.ZERO;
        BigDecimal remaining = budget.getAmount().subtract(safeSpent);
        double utilization = budget.getAmount().compareTo(BigDecimal.ZERO) > 0
                ? safeSpent.multiply(BigDecimal.valueOf(100))
                        .divide(budget.getAmount(), 2, RoundingMode.HALF_UP)
                        .doubleValue()
                : 0.0;

        BudgetStatus status = determineStatus(utilization);

        return BudgetResponse.builder()
                .id(budget.getId())
                .categoryId(budget.getCategory().getId())
                .categoryName(budget.getCategory().getName())
                .amount(budget.getAmount())
                .spentAmount(safeSpent)
                .remainingAmount(remaining)
                .utilizationPercentage(utilization)
                .status(status)
                .month(budget.getMonth())
                .year(budget.getYear())
                .createdAt(budget.getCreatedAt())
                .updatedAt(budget.getUpdatedAt())
                .build();
    }

    private BudgetStatus determineStatus(double utilizationPercentage) {
        if (utilizationPercentage < 70.0) {
            return BudgetStatus.SAFE;
        }
        if (utilizationPercentage <= 90.0) {
            return BudgetStatus.WARNING;
        }
        return BudgetStatus.EXCEEDED;
    }
}
