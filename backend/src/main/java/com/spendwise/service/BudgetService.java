package com.spendwise.service;

import com.spendwise.dto.budget.BudgetRequest;
import com.spendwise.dto.budget.BudgetResponse;

import java.util.List;

public interface BudgetService {

    BudgetResponse createBudget(Long userId, BudgetRequest request);

    List<BudgetResponse> getBudgets(Long userId, Integer month, Integer year);

    BudgetResponse getBudgetById(Long userId, Long budgetId);

    BudgetResponse updateBudget(Long userId, Long budgetId, BudgetRequest request);

    void deleteBudget(Long userId, Long budgetId);
}
