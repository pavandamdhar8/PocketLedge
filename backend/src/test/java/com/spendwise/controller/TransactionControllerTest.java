package com.spendwise.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spendwise.dto.transaction.TransactionRequest;
import com.spendwise.dto.transaction.TransactionResponse;
import com.spendwise.enums.TransactionType;
import com.spendwise.exception.GlobalExceptionHandler;
import com.spendwise.exception.TransactionNotFoundException;
import com.spendwise.security.CustomUserDetailsService;
import com.spendwise.security.JwtAuthenticationEntryPoint;
import com.spendwise.security.JwtTokenProvider;
import com.spendwise.security.SecurityUtils;
import com.spendwise.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TransactionController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TransactionService transactionService;
    @MockitoBean
    private SecurityUtils securityUtils;
    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    @MockitoBean
    private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Test
    void createTransaction_ValidInput_Returns201Created() throws Exception {
        TransactionRequest request = TransactionRequest.builder()
                .type(TransactionType.EXPENSE)
                .amount(new BigDecimal("500.00"))
                .categoryId(1L)
                .description("Dinner")
                .transactionDate(LocalDate.of(2026, 12, 13))
                .build();

        TransactionResponse response = TransactionResponse.builder()
                .id(10L)
                .type(TransactionType.EXPENSE)
                .amount(new BigDecimal("500.00"))
                .categoryId(1L)
                .categoryName("Food")
                .description("Dinner")
                .transactionDate(LocalDate.of(2026, 12, 13))
                .build();

        when(securityUtils.getCurrentUserId()).thenReturn(1L);
        when(transactionService.createTransaction(eq(1L), any(TransactionRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.categoryName").value("Food"))
                .andExpect(jsonPath("$.amount").value(500.00));
    }

    @Test
    void createTransaction_NegativeAmount_Returns400ValidationError() throws Exception {
        TransactionRequest invalid = TransactionRequest.builder()
                .type(TransactionType.EXPENSE)
                .amount(new BigDecimal("-50.00"))
                .categoryId(1L)
                .transactionDate(LocalDate.of(2026, 12, 13))
                .build();

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.validationErrors.amount").exists());
    }

    @Test
    void getTransactionById_Missing_Returns404NotFound() throws Exception {
        when(securityUtils.getCurrentUserId()).thenReturn(1L);
        when(transactionService.getTransactionById(1L, 99L)).thenThrow(new TransactionNotFoundException(99L));

        mockMvc.perform(get("/api/transactions/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Transaction not found with id: 99"));
    }
}
