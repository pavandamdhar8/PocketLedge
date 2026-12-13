package com.spendwise.service.impl;

import com.spendwise.dto.transaction.PagedResponse;
import com.spendwise.dto.transaction.TransactionRequest;
import com.spendwise.dto.transaction.TransactionResponse;
import com.spendwise.entity.Category;
import com.spendwise.entity.Transaction;
import com.spendwise.entity.User;
import com.spendwise.enums.TransactionType;
import com.spendwise.exception.InvalidOperationException;
import com.spendwise.exception.TransactionNotFoundException;
import com.spendwise.exception.UnauthorizedResourceException;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private User owner;
    private User otherUser;
    private Category foodCategory;
    private Category salaryCategory;
    private Transaction sampleTransaction;

    @BeforeEach
    void setUp() {
        owner = User.builder().id(1L).name("Owner").email("owner@test.com").build();
        otherUser = User.builder().id(2L).name("Other").email("other@test.com").build();
        foodCategory = Category.builder().id(10L).user(owner).name("Food").type(TransactionType.EXPENSE).build();
        salaryCategory = Category.builder().id(20L).user(owner).name("Salary").type(TransactionType.INCOME).build();

        sampleTransaction = Transaction.builder()
                .id(100L)
                .user(owner)
                .category(foodCategory)
                .type(TransactionType.EXPENSE)
                .amount(new BigDecimal("450.00"))
                .description("Team Lunch")
                .transactionDate(LocalDate.of(2026, 12, 10))
                .build();
    }

    @Test
    void createTransaction_Success_ReturnsSavedTransactionResponse() {
        TransactionRequest request = TransactionRequest.builder()
                .type(TransactionType.EXPENSE)
                .amount(new BigDecimal("450.00"))
                .categoryId(10L)
                .description("  Team Lunch  ")
                .transactionDate(LocalDate.of(2026, 12, 10))
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(foodCategory));
        when(transactionRepository.save(any(Transaction.class))).thenReturn(sampleTransaction);

        TransactionResponse response = transactionService.createTransaction(1L, request);

        assertNotNull(response);
        assertEquals(100L, response.getId());
        assertEquals(new BigDecimal("450.00"), response.getAmount());
        assertEquals("Food", response.getCategoryName());
        assertEquals(TransactionType.EXPENSE, response.getType());
    }

    @Test
    void createTransaction_CategoryTypeMismatch_ThrowsInvalidOperationException() {
        TransactionRequest request = TransactionRequest.builder()
                .type(TransactionType.EXPENSE)
                .amount(new BigDecimal("1000.00"))
                .categoryId(20L)
                .description("Invalid combo")
                .transactionDate(LocalDate.now())
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(categoryRepository.findById(20L)).thenReturn(Optional.of(salaryCategory));

        assertThrows(InvalidOperationException.class, () -> transactionService.createTransaction(1L, request));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void getTransactionById_Success_ReturnsTransaction() {
        when(transactionRepository.findById(100L)).thenReturn(Optional.of(sampleTransaction));

        TransactionResponse response = transactionService.getTransactionById(1L, 100L);

        assertEquals(100L, response.getId());
        assertEquals("Team Lunch", response.getDescription());
    }

    @Test
    void getTransactionById_NotFound_ThrowsTransactionNotFoundException() {
        when(transactionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class, () -> transactionService.getTransactionById(1L, 999L));
    }

    @Test
    void getTransactionById_DifferentUser_ThrowsUnauthorizedResourceException() {
        when(transactionRepository.findById(100L)).thenReturn(Optional.of(sampleTransaction));

        assertThrows(UnauthorizedResourceException.class,
                () -> transactionService.getTransactionById(otherUser.getId(), 100L));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getTransactions_ReturnsPagedResponse() {
        when(transactionRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleTransaction)));

        PagedResponse<TransactionResponse> result = transactionService.getTransactions(
                1L, TransactionType.EXPENSE, null, null, null, "lunch", 0, 10, "transactionDate", "desc"
        );

        assertEquals(1, result.getContent().size());
        assertEquals(1L, result.getTotalElements());
        assertEquals("Food", result.getContent().get(0).getCategoryName());
    }
}
