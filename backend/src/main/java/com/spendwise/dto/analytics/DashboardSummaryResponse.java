package com.spendwise.dto.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryResponse {

    private BigDecimal totalIncome;
    private BigDecimal totalExpenses;
    private BigDecimal currentBalance;
    private BigDecimal monthlyIncome;
    private BigDecimal monthlyExpenses;
    private BigDecimal monthlySavings;
    private long transactionCount;
    private BigDecimal totalBudget;
    private BigDecimal totalBudgetSpent;
    private double budgetUtilizationPercentage;
    private String highestSpendingCategory;
    private BigDecimal highestSpendingCategoryAmount;
    private BigDecimal averageMonthlySpending;
    private int selectedMonth;
    private int selectedYear;
}
