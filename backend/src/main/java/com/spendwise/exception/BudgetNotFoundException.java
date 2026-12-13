package com.spendwise.exception;

public class BudgetNotFoundException extends ResourceNotFoundException {

    public BudgetNotFoundException(Long id) {
        super("Budget not found with id: " + id);
    }
}
