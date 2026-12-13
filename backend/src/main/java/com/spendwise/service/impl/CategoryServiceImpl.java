package com.spendwise.service.impl;

import com.spendwise.dto.category.CategoryRequest;
import com.spendwise.dto.category.CategoryResponse;
import com.spendwise.entity.Category;
import com.spendwise.entity.User;
import com.spendwise.enums.TransactionType;
import com.spendwise.exception.CategoryNotFoundException;
import com.spendwise.exception.DuplicateResourceException;
import com.spendwise.exception.InvalidOperationException;
import com.spendwise.exception.ResourceInUseException;
import com.spendwise.exception.UnauthorizedResourceException;
import com.spendwise.exception.UserNotFoundException;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.repository.UserRepository;
import com.spendwise.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private static final List<String> DEFAULT_EXPENSE_CATEGORIES = List.of(
            "Food", "Travel", "Shopping", "Education", "Bills", "Entertainment", "Health", "Other"
    );

    private static final List<String> DEFAULT_INCOME_CATEGORIES = List.of(
            "Salary", "Freelance", "Business", "Other"
    );

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;

    @Override
    @Transactional
    public void seedDefaultCategoriesForUser(User user) {
        List<Category> defaults = new ArrayList<>();
        for (String name : DEFAULT_EXPENSE_CATEGORIES) {
            defaults.add(buildDefaultCategory(user, name, TransactionType.EXPENSE));
        }
        for (String name : DEFAULT_INCOME_CATEGORIES) {
            defaults.add(buildDefaultCategory(user, name, TransactionType.INCOME));
        }
        categoryRepository.saveAll(defaults);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories(Long userId, TransactionType type) {
        List<Category> categories = (type != null)
                ? categoryRepository.findByUserIdAndTypeOrderByNameAsc(userId, type)
                : categoryRepository.findByUserIdOrderByTypeAscNameAsc(userId);
        return categories.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long userId, Long categoryId) {
        Category category = findOwnedCategory(userId, categoryId);
        return mapToResponse(category);
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(Long userId, CategoryRequest request) {
        String trimmedName = request.getName().trim();
        if (categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, trimmedName, request.getType())) {
            throw new DuplicateResourceException(
                    "Category '" + trimmedName + "' already exists for type " + request.getType()
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));

        Category category = Category.builder()
                .user(user)
                .name(trimmedName)
                .type(request.getType())
                .isDefault(false)
                .build();

        return mapToResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Long userId, Long categoryId, CategoryRequest request) {
        Category category = findOwnedCategory(userId, categoryId);
        String trimmedName = request.getName().trim();

        boolean typeChanged = category.getType() != request.getType();
        if (typeChanged && isCategoryInUse(categoryId)) {
            throw new InvalidOperationException("Cannot change type of a category already used by transactions or budgets");
        }

        boolean nameOrTypeChanged = !category.getName().equalsIgnoreCase(trimmedName) || typeChanged;
        if (nameOrTypeChanged && categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, trimmedName, request.getType())) {
            throw new DuplicateResourceException(
                    "Category '" + trimmedName + "' already exists for type " + request.getType()
            );
        }

        category.setName(trimmedName);
        category.setType(request.getType());
        return mapToResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void deleteCategory(Long userId, Long categoryId) {
        Category category = findOwnedCategory(userId, categoryId);
        if (isCategoryInUse(categoryId)) {
            throw new ResourceInUseException(
                    "Cannot delete category '" + category.getName() + "' because it is linked to existing transactions or budgets"
            );
        }
        categoryRepository.delete(category);
    }

    private Category findOwnedCategory(Long userId, Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
        if (!category.getUser().getId().equals(userId)) {
            throw new UnauthorizedResourceException("You do not have permission to access this category");
        }
        return category;
    }

    private boolean isCategoryInUse(Long categoryId) {
        return transactionRepository.existsByCategoryId(categoryId)
                || budgetRepository.existsByCategoryId(categoryId);
    }

    private Category buildDefaultCategory(User user, String name, TransactionType type) {
        return Category.builder()
                .user(user)
                .name(name)
                .type(type)
                .isDefault(true)
                .build();
    }

    private CategoryResponse mapToResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .type(category.getType())
                .isDefault(category.isDefault())
                .createdAt(category.getCreatedAt())
                .build();
    }
}
