package com.spendwise.service;

import com.spendwise.dto.category.CategoryRequest;
import com.spendwise.dto.category.CategoryResponse;
import com.spendwise.entity.User;
import com.spendwise.enums.TransactionType;

import java.util.List;

public interface CategoryService {

    void seedDefaultCategoriesForUser(User user);

    List<CategoryResponse> getCategories(Long userId, TransactionType type);

    CategoryResponse getCategoryById(Long userId, Long categoryId);

    CategoryResponse createCategory(Long userId, CategoryRequest request);

    CategoryResponse updateCategory(Long userId, Long categoryId, CategoryRequest request);

    void deleteCategory(Long userId, Long categoryId);
}
