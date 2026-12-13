package com.spendwise.controller;

import com.spendwise.dto.analytics.CategoryExpenseResponse;
import com.spendwise.dto.analytics.DashboardSummaryResponse;
import com.spendwise.dto.analytics.MonthlyTrendResponse;
import com.spendwise.dto.budget.BudgetResponse;
import com.spendwise.security.SecurityUtils;
import com.spendwise.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final SecurityUtils securityUtils;

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> getSummary(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(analyticsService.getDashboardSummary(
                securityUtils.getCurrentUserId(), month, year
        ));
    }

    @GetMapping({"/category-expenses", "/category"})
    public ResponseEntity<List<CategoryExpenseResponse>> getCategoryExpenses(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(analyticsService.getCategoryExpenses(
                securityUtils.getCurrentUserId(), month, year
        ));
    }

    @GetMapping("/monthly")
    public ResponseEntity<List<MonthlyTrendResponse>> getMonthlyTrend(
            @RequestParam(required = false) Integer months,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(analyticsService.getMonthlyTrend(
                securityUtils.getCurrentUserId(), months, year
        ));
    }

    @GetMapping("/budget-status")
    public ResponseEntity<List<BudgetResponse>> getBudgetStatus(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(analyticsService.getBudgetStatus(
                securityUtils.getCurrentUserId(), month, year
        ));
    }
}
