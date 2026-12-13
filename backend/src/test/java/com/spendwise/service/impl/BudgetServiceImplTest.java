package com.spendwise.service.impl;

import com.spendwise.dto.budget.BudgetRequest;
import com.spendwise.dto.budget.BudgetResponse;
import com.spendwise.entity.Budget;
import com.spendwise.entity.Category;
import com.spendwise.entity.User;
import com.spendwise.enums.BudgetStatus;
import com.spendwise.enums.TransactionType;
import com.spendwise.exception.BudgetNotFoundException;
import com.spendwise.exception.DuplicateResourceException;
import com.spendwise.exception.InvalidOperationException;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BudgetServiceImplTest {

    @Mock
    private BudgetRepository budgetRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private BudgetServiceImpl budgetService;

    private User user;
    private Category foodCategory;
    private Category travelCategory;
    private Category shoppingCategory;
    private Category salaryCategory;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).name("Aarav").email("aarav@test.com").build();
        foodCategory = Category.builder().id(10L).user(user).name("Food").type(TransactionType.EXPENSE).build();
        travelCategory = Category.builder().id(11L).user(user).name("Travel").type(TransactionType.EXPENSE).build();
        shoppingCategory = Category.builder().id(12L).user(user).name("Shopping").type(TransactionType.EXPENSE).build();
        salaryCategory = Category.builder().id(20L).user(user).name("Salary").type(TransactionType.INCOME).build();
    }

    @Test
    void createBudget_CalculatesWarningStatusCorrectly() {
        BudgetRequest request = BudgetRequest.builder()
                .categoryId(10L)
                .amount(new BigDecimal("5000.00"))
                .month(12)
                .year(2026)
                .build();

        Budget saved = Budget.builder()
                .id(1L)
                .user(user)
                .category(foodCategory)
                .amount(new BigDecimal("5000.00"))
                .month(12)
                .year(2026)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(foodCategory));
        when(budgetRepository.existsByUserIdAndCategoryIdAndMonthAndYear(1L, 10L, 12, 2026)).thenReturn(false);
        when(budgetRepository.save(any(Budget.class))).thenReturn(saved);
        when(transactionRepository.sumAmountByUserIdAndCategoryIdAndTypeAndDateBetween(
                1L, 10L, TransactionType.EXPENSE, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(new BigDecimal("3800.00"));

        BudgetResponse response = budgetService.createBudget(1L, request);

        assertEquals(new BigDecimal("3800.00"), response.getSpentAmount());
        assertEquals(new BigDecimal("1200.00"), response.getRemainingAmount());
        assertEquals(76.0, response.getUtilizationPercentage());
        assertEquals(BudgetStatus.WARNING, response.getStatus());
    }

    @Test
    void getBudgets_ComputesSafeWarningAndExceededStatuses() {
        Budget foodBudget = Budget.builder().id(1L).user(user).category(foodCategory)
                .amount(new BigDecimal("5000.00")).month(12).year(2026).build();
        Budget travelBudget = Budget.builder().id(2L).user(user).category(travelCategory)
                .amount(new BigDecimal("4000.00")).month(12).year(2026).build();
        Budget shoppingBudget = Budget.builder().id(3L).user(user).category(shoppingCategory)
                .amount(new BigDecimal("3000.00")).month(12).year(2026).build();

        when(budgetRepository.findByUserIdAndMonthAndYearOrderByCategoryNameAsc(1L, 12, 2026))
                .thenReturn(List.of(foodBudget, shoppingBudget, travelBudget));
        when(transactionRepository.findCategoryExpensesByUserIdAndDateBetween(
                1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(
                        new Object[]{10L, "Food", new BigDecimal("2000.00")},      // 40% -> SAFE
                        new Object[]{11L, "Travel", new BigDecimal("3200.00")},    // 80% -> WARNING
                        new Object[]{12L, "Shopping", new BigDecimal("3300.00")}   // 110% -> EXCEEDED
                ));

        List<BudgetResponse> results = budgetService.getBudgets(1L, 12, 2026);

        assertEquals(3, results.size());
        assertEquals(BudgetStatus.SAFE, results.get(0).getStatus());
        assertEquals(BudgetStatus.EXCEEDED, results.get(1).getStatus());
        assertEquals(new BigDecimal("-300.00"), results.get(1).getRemainingAmount());
        assertEquals(BudgetStatus.WARNING, results.get(2).getStatus());
    }

    @Test
    void createBudget_IncomeCategory_ThrowsInvalidOperationException() {
        BudgetRequest request = new BudgetRequest(20L, new BigDecimal("5000.00"), 12, 2026);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findById(20L)).thenReturn(Optional.of(salaryCategory));

        assertThrows(InvalidOperationException.class, () -> budgetService.createBudget(1L, request));
    }

    @Test
    void createBudget_DuplicateMonthCategory_ThrowsDuplicateResourceException() {
        BudgetRequest request = new BudgetRequest(10L, new BigDecimal("5000.00"), 12, 2026);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(foodCategory));
        when(budgetRepository.existsByUserIdAndCategoryIdAndMonthAndYear(1L, 10L, 12, 2026)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> budgetService.createBudget(1L, request));
    }

    @Test
    void getBudgetById_NotFound_ThrowsBudgetNotFoundException() {
        when(budgetRepository.findById(888L)).thenReturn(Optional.empty());

        assertThrows(BudgetNotFoundException.class, () -> budgetService.getBudgetById(1L, 888L));
    }
}
