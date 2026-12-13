package com.spendwise.service;

import com.spendwise.dto.analytics.CategoryExpenseResponse;
import com.spendwise.dto.analytics.DashboardSummaryResponse;
import com.spendwise.dto.analytics.MonthlyTrendResponse;
import com.spendwise.dto.budget.BudgetResponse;

import java.util.List;

public interface AnalyticsService {

    DashboardSummaryResponse getDashboardSummary(Long userId, Integer month, Integer year);

    List<CategoryExpenseResponse> getCategoryExpenses(Long userId, Integer month, Integer year);

    List<MonthlyTrendResponse> getMonthlyTrend(Long userId, Integer months, Integer year);

    List<BudgetResponse> getBudgetStatus(Long userId, Integer month, Integer year);
}
