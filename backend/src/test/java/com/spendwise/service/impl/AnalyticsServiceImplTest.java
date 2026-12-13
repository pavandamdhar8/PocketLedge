package com.spendwise.service.impl;

import com.spendwise.dto.analytics.CategoryExpenseResponse;
import com.spendwise.dto.analytics.DashboardSummaryResponse;
import com.spendwise.dto.analytics.MonthlyTrendResponse;
import com.spendwise.dto.budget.BudgetResponse;
import com.spendwise.enums.BudgetStatus;
import com.spendwise.enums.TransactionType;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.service.BudgetService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private BudgetService budgetService;

    @InjectMocks
    private AnalyticsServiceImpl analyticsService;

    @Test
    void getDashboardSummary_CalculatesBalancesSavingsAndAverages() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        when(transactionRepository.sumAmountByUserIdAndType(1L, TransactionType.INCOME))
                .thenReturn(new BigDecimal("150000.00"));
        when(transactionRepository.sumAmountByUserIdAndType(1L, TransactionType.EXPENSE))
                .thenReturn(new BigDecimal("60000.00"));
        when(transactionRepository.sumAmountByUserIdAndTypeAndDateBetween(1L, TransactionType.INCOME, start, end))
                .thenReturn(new BigDecimal("80000.00"));
        when(transactionRepository.sumAmountByUserIdAndTypeAndDateBetween(1L, TransactionType.EXPENSE, start, end))
                .thenReturn(new BigDecimal("25000.00"));
        when(transactionRepository.countByUserId(1L)).thenReturn(14L);

        when(budgetService.getBudgets(1L, 12, 2026)).thenReturn(List.of(
                BudgetResponse.builder()
                        .amount(new BigDecimal("10000.00"))
                        .spentAmount(new BigDecimal("7500.00"))
                        .status(BudgetStatus.WARNING)
                        .build()
        ));

        when(transactionRepository.findCategoryExpensesByUserIdAndDateBetween(1L, start, end))
                .thenReturn(List.of(
                        new Object[]{1L, "Bills", new BigDecimal("15000.00")},
                        new Object[]{2L, "Food", new BigDecimal("10000.00")}
                ));

        when(transactionRepository.findAllMonthlyExpenseTotalsByUserId(1L))
                .thenReturn(List.of(
                        new Object[]{2026, 11, new BigDecimal("35000.00")},
                        new Object[]{2026, 12, new BigDecimal("25000.00")}
                ));

        DashboardSummaryResponse summary = analyticsService.getDashboardSummary(1L, 12, 2026);

        assertEquals(new BigDecimal("90000.00"), summary.getCurrentBalance());
        assertEquals(new BigDecimal("55000.00"), summary.getMonthlySavings());
        assertEquals(14L, summary.getTransactionCount());
        assertEquals(75.0, summary.getBudgetUtilizationPercentage());
        assertEquals("Bills", summary.getHighestSpendingCategory());
        assertEquals(new BigDecimal("15000.00"), summary.getHighestSpendingCategoryAmount());
        assertEquals(new BigDecimal("30000.00"), summary.getAverageMonthlySpending());
    }

    @Test
    void getCategoryExpenses_ComputesPercentages() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        when(transactionRepository.findCategoryExpensesByUserIdAndDateBetween(1L, start, end))
                .thenReturn(List.of(
                        new Object[]{1L, "Food", new BigDecimal("3000.00")},
                        new Object[]{2L, "Travel", new BigDecimal("1000.00")}
                ));

        List<CategoryExpenseResponse> result = analyticsService.getCategoryExpenses(1L, 12, 2026);

        assertEquals(2, result.size());
        assertEquals(75.0, result.get(0).getPercentage());
        assertEquals(25.0, result.get(1).getPercentage());
    }

    @Test
    void getMonthlyTrend_ForSpecificYear_ReturnsTwelveMonths() {
        when(transactionRepository.findMonthlyTotalsByUserIdAndDateBetween(
                1L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(
                        new Object[]{2026, 12, TransactionType.INCOME, new BigDecimal("75000.00")},
                        new Object[]{2026, 12, TransactionType.EXPENSE, new BigDecimal("30000.00")}
                ));

        List<MonthlyTrendResponse> trend = analyticsService.getMonthlyTrend(1L, null, 2026);

        assertEquals(12, trend.size());
        MonthlyTrendResponse dec = trend.get(11);
        assertEquals("Dec 2026", dec.getLabel());
        assertEquals(new BigDecimal("75000.00"), dec.getIncome());
        assertEquals(new BigDecimal("30000.00"), dec.getExpense());
        assertEquals(new BigDecimal("45000.00"), dec.getSavings());
    }
}
