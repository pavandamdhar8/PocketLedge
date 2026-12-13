package com.spendwise.service.impl;

import com.spendwise.dto.transaction.PagedResponse;
import com.spendwise.dto.transaction.TransactionRequest;
import com.spendwise.dto.transaction.TransactionResponse;
import com.spendwise.entity.Category;
import com.spendwise.entity.Transaction;
import com.spendwise.entity.User;
import com.spendwise.enums.TransactionType;
import com.spendwise.exception.CategoryNotFoundException;
import com.spendwise.exception.InvalidOperationException;
import com.spendwise.exception.TransactionNotFoundException;
import com.spendwise.exception.UnauthorizedResourceException;
import com.spendwise.exception.UserNotFoundException;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.repository.UserRepository;
import com.spendwise.service.TransactionService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("transactionDate", "amount", "createdAt");

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public TransactionResponse createTransaction(Long userId, TransactionRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));
        Category category = findOwnedCategory(userId, request.getCategoryId());
        validateCategoryTypeMatch(category, request.getType());

        Transaction transaction = Transaction.builder()
                .user(user)
                .category(category)
                .type(request.getType())
                .amount(request.getAmount())
                .description(normalizeDescription(request.getDescription()))
                .transactionDate(request.getTransactionDate())
                .build();

        return mapToResponse(transactionRepository.save(transaction));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<TransactionResponse> getTransactions(
            Long userId,
            TransactionType type,
            Long categoryId,
            LocalDate startDate,
            LocalDate endDate,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new InvalidOperationException("Start date cannot be after end date");
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String resolvedSortField = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "transactionDate";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;

        Pageable pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(direction, resolvedSortField).and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Specification<Transaction> spec = buildFilterSpecification(userId, type, categoryId, startDate, endDate, search);
        Page<Transaction> resultPage = transactionRepository.findAll(spec, pageable);

        List<TransactionResponse> content = resultPage.getContent().stream()
                .map(this::mapToResponse)
                .toList();

        return PagedResponse.<TransactionResponse>builder()
                .content(content)
                .page(resultPage.getNumber())
                .size(resultPage.getSize())
                .totalElements(resultPage.getTotalElements())
                .totalPages(resultPage.getTotalPages())
                .last(resultPage.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(Long userId, Long transactionId) {
        Transaction transaction = findOwnedTransaction(userId, transactionId);
        return mapToResponse(transaction);
    }

    @Override
    @Transactional
    public TransactionResponse updateTransaction(Long userId, Long transactionId, TransactionRequest request) {
        Transaction transaction = findOwnedTransaction(userId, transactionId);
        Category category = findOwnedCategory(userId, request.getCategoryId());
        validateCategoryTypeMatch(category, request.getType());

        transaction.setCategory(category);
        transaction.setType(request.getType());
        transaction.setAmount(request.getAmount());
        transaction.setDescription(normalizeDescription(request.getDescription()));
        transaction.setTransactionDate(request.getTransactionDate());

        return mapToResponse(transactionRepository.save(transaction));
    }

    @Override
    @Transactional
    public void deleteTransaction(Long userId, Long transactionId) {
        Transaction transaction = findOwnedTransaction(userId, transactionId);
        transactionRepository.delete(transaction);
    }

    private Specification<Transaction> buildFilterSpecification(
            Long userId,
            TransactionType type,
            Long categoryId,
            LocalDate startDate,
            LocalDate endDate,
            String search) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("user").get("id"), userId));

            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("transactionDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("transactionDate"), endDate));
            }
            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                Predicate descriptionMatch = cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern);
                Predicate categoryMatch = cb.like(cb.lower(root.get("category").get("name")), pattern);
                predicates.add(cb.or(descriptionMatch, categoryMatch));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Transaction findOwnedTransaction(Long userId, Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));
        if (!transaction.getUser().getId().equals(userId)) {
            throw new UnauthorizedResourceException("You do not have permission to access this transaction");
        }
        return transaction;
    }

    private Category findOwnedCategory(Long userId, Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
        if (!category.getUser().getId().equals(userId)) {
            throw new UnauthorizedResourceException("You do not have permission to use this category");
        }
        return category;
    }

    private void validateCategoryTypeMatch(Category category, TransactionType type) {
        if (category.getType() != type) {
            throw new InvalidOperationException(
                    "Category '" + category.getName() + "' is of type " + category.getType()
                            + " and cannot be used for " + type + " transactions"
            );
        }
    }

    private String normalizeDescription(String description) {
        return description == null ? "" : description.trim();
    }

    private TransactionResponse mapToResponse(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .type(transaction.getType())
                .amount(transaction.getAmount())
                .categoryId(transaction.getCategory().getId())
                .categoryName(transaction.getCategory().getName())
                .description(transaction.getDescription())
                .transactionDate(transaction.getTransactionDate())
                .createdAt(transaction.getCreatedAt())
                .updatedAt(transaction.getUpdatedAt())
                .build();
    }
}
