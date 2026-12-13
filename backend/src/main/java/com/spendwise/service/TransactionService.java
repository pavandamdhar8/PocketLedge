package com.spendwise.service;

import com.spendwise.dto.transaction.PagedResponse;
import com.spendwise.dto.transaction.TransactionRequest;
import com.spendwise.dto.transaction.TransactionResponse;
import com.spendwise.enums.TransactionType;

import java.time.LocalDate;

public interface TransactionService {

    TransactionResponse createTransaction(Long userId, TransactionRequest request);

    PagedResponse<TransactionResponse> getTransactions(
            Long userId,
            TransactionType type,
            Long categoryId,
            LocalDate startDate,
            LocalDate endDate,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir
    );

    TransactionResponse getTransactionById(Long userId, Long transactionId);

    TransactionResponse updateTransaction(Long userId, Long transactionId, TransactionRequest request);

    void deleteTransaction(Long userId, Long transactionId);
}
