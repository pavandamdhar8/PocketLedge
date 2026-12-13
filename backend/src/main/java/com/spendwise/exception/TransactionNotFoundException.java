package com.spendwise.exception;

public class TransactionNotFoundException extends ResourceNotFoundException {

    public TransactionNotFoundException(Long id) {
        super("Transaction not found with id: " + id);
    }
}
