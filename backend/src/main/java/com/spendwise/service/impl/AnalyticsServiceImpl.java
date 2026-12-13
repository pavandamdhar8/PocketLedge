package com.spendwise.service.impl;

import com.spendwise.dto.analytics.CategoryExpenseResponse;
import com.spendwise.dto.analytics.DashboardSummaryResponse;
import com.spendwise.dto.analytics.MonthlyTrendResponse;
import com.spendwise.dto.budget.BudgetResponse;
import com.spendwise.enums.TransactionType;
import com.spendwise.exception.InvalidOperationException;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.service.AnalyticsService;
import com.spendwise.service.BudgetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private final TransactionRepository transactionRepository;
    private final BudgetService budgetService;

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary(Long userId, Integer month, Integer year) {
        YearMonth selectedMonth = resolveTargetMonth(month, year);
        LocalDate monthStart = selectedMonth.atDay(1);
        LocalDate monthEnd = selectedMonth.atEndOfMonth();

        BigDecimal totalIncome = zeroIfNull(
                transactionRepository.sumAmountByUserIdAndType(userId, TransactionType.INCOME)
        );
        BigDecimal totalExpenses = zeroIfNull(
                transactionRepository.sumAmountByUserIdAndType(userId, TransactionType.EXPENSE)
        );
        BigDecimal currentBalance = totalIncome.subtract(totalExpenses);

        BigDecimal monthlyIncome = zeroIfNull(
                transactionRepository.sumAmountByUserIdAndTypeAndDateBetween(
                        userId, TransactionType.INCOME, monthStart, monthEnd
                )
        );
        BigDecimal monthlyExpenses = zeroIfNull(
                transactionRepository.sumAmountByUserIdAndTypeAndDateBetween(
                        userId, TransactionType.EXPENSE, monthStart, monthEnd
                )
        );
        BigDecimal monthlySavings = monthlyIncome.subtract(monthlyExpenses);

        long transactionCount = transactionRepository.countByUserId(userId);

        List<BudgetResponse> budgets = budgetService.getBudgets(
                userId, selectedMonth.getMonthValue(), selectedMonth.getYear()
        );
        BigDecimal totalBudget = budgets.stream()
                .map(BudgetResponse::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalBudgetSpent = budgets.stream()
                .map(BudgetResponse::getSpentAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        double budgetUtilization = totalBudget.compareTo(BigDecimal.ZERO) > 0
                ? totalBudgetSpent.multiply(BigDecimal.valueOf(100))
                        .divide(totalBudget, 2, RoundingMode.HALF_UP)
                        .doubleValue()
                : 0.0;

        List<CategoryExpenseResponse> categoryExpenses = getCategoryExpenses(
                userId, selectedMonth.getMonthValue(), selectedMonth.getYear()
        );
        String highestCategory = categoryExpenses.isEmpty()
                ? "None"
                : categoryExpenses.get(0).getCategoryName();
        BigDecimal highestCategoryAmount = categoryExpenses.isEmpty()
                ? BigDecimal.ZERO
                : categoryExpenses.get(0).getTotalAmount();

        BigDecimal averageMonthlySpending = calculateAverageMonthlySpending(userId);

        return DashboardSummaryResponse.builder()
                .totalIncome(totalIncome)
                .totalExpenses(totalExpenses)
                .currentBalance(currentBalance)
                .monthlyIncome(monthlyIncome)
                .monthlyExpenses(monthlyExpenses)
                .monthlySavings(monthlySavings)
                .transactionCount(transactionCount)
                .totalBudget(totalBudget)
                .totalBudgetSpent(totalBudgetSpent)
                .budgetUtilizationPercentage(budgetUtilization)
                .highestSpendingCategory(highestCategory)
                .highestSpendingCategoryAmount(highestCategoryAmount)
                .averageMonthlySpending(averageMonthlySpending)
                .selectedMonth(selectedMonth.getMonthValue())
                .selectedYear(selectedMonth.getYear())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryExpenseResponse> getCategoryExpenses(Long userId, Integer month, Integer year) {
        YearMonth selectedMonth = resolveTargetMonth(month, year);
        List<Object[]> rows = transactionRepository.findCategoryExpensesByUserIdAndDateBetween(
                userId, selectedMonth.atDay(1), selectedMonth.atEndOfMonth()
        );

        if (rows.isEmpty()) {
            return List.of();
        }

        BigDecimal totalExpense = rows.stream()
                .map(row -> (BigDecimal) row[2])
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<CategoryExpenseResponse> responses = new ArrayList<>();
        for (Object[] row : rows) {
            Long categoryId = ((Number) row[0]).longValue();
            String categoryName = (String) row[1];
            BigDecimal amount = (BigDecimal) row[2];
            double percentage = totalExpense.compareTo(BigDecimal.ZERO) > 0
                    ? amount.multiply(BigDecimal.valueOf(100))
                            .divide(totalExpense, 2, RoundingMode.HALF_UP)
                            .doubleValue()
                    : 0.0;

            responses.add(CategoryExpenseResponse.builder()
                    .categoryId(categoryId)
                    .categoryName(categoryName)
                    .totalAmount(amount)
                    .percentage(percentage)
                    .build());
        }
        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MonthlyTrendResponse> getMonthlyTrend(Long userId, Integer months, Integer year) {
        Map<YearMonth, BigDecimal[]> monthlyBuckets = new LinkedHashMap<>();
        LocalDate startDate;
        LocalDate endDate;

        if (year != null) {
            if (year < 2000 || year > 2100) {
                throw new InvalidOperationException("Year must be between 2000 and 2100");
            }
            for (int m = 1; m <= 12; m++) {
                monthlyBuckets.put(YearMonth.of(year, m), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            }
            startDate = LocalDate.of(year, 1, 1);
            endDate = LocalDate.of(year, 12, 31);
        } else {
            int count = (months != null) ? Math.min(Math.max(months, 1), 24) : 6;
            YearMonth current = YearMonth.now();
            YearMonth startMonth = current.minusMonths(count - 1L);
            for (int i = 0; i < count; i++) {
                monthlyBuckets.put(startMonth.plusMonths(i), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            }
            startDate = startMonth.atDay(1);
            endDate = current.atEndOfMonth();
        }

        List<Object[]> rows = transactionRepository.findMonthlyTotalsByUserIdAndDateBetween(
                userId, startDate, endDate
        );

        for (Object[] row : rows) {
            int rowYear = ((Number) row[0]).intValue();
            int rowMonth = ((Number) row[1]).intValue();
            TransactionType type = (TransactionType) row[2];
            BigDecimal amount = (BigDecimal) row[3];

            YearMonth key = YearMonth.of(rowYear, rowMonth);
            BigDecimal[] totals = monthlyBuckets.get(key);
            if (totals != null) {
                if (type == TransactionType.INCOME) {
                    totals[0] = amount;
                } else if (type == TransactionType.EXPENSE) {
                    totals[1] = amount;
                }
            }
        }

        List<MonthlyTrendResponse> trend = new ArrayList<>(monthlyBuckets.size());
        for (Map.Entry<YearMonth, BigDecimal[]> entry : monthlyBuckets.entrySet()) {
            YearMonth ym = entry.getKey();
            BigDecimal income = entry.getValue()[0];
            BigDecimal expense = entry.getValue()[1];
            String label = ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + ym.getYear();

            trend.add(MonthlyTrendResponse.builder()
                    .year(ym.getYear())
                    .month(ym.getMonthValue())
                    .label(label)
                    .income(income)
                    .expense(expense)
                    .savings(income.subtract(expense))
                    .build());
        }
        return trend;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgetStatus(Long userId, Integer month, Integer year) {
        return budgetService.getBudgets(userId, month, year);
    }

    private BigDecimal calculateAverageMonthlySpending(Long userId) {
        List<Object[]> monthlyExpenses = transactionRepository.findAllMonthlyExpenseTotalsByUserId(userId);
        if (monthlyExpenses.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = monthlyExpenses.stream()
                .map(row -> (BigDecimal) row[2])
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(monthlyExpenses.size()), 2, RoundingMode.HALF_UP);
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

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
