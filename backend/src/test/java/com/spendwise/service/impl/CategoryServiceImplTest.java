package com.spendwise.service.impl;

import com.spendwise.dto.category.CategoryRequest;
import com.spendwise.dto.category.CategoryResponse;
import com.spendwise.entity.Category;
import com.spendwise.entity.User;
import com.spendwise.enums.TransactionType;
import com.spendwise.exception.DuplicateResourceException;
import com.spendwise.exception.ResourceInUseException;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private BudgetRepository budgetRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void createCategory_Success() {
        User user = User.builder().id(1L).name("Aarav").email("a@test.com").build();
        Category saved = Category.builder().id(5L).user(user).name("Fitness").type(TransactionType.EXPENSE).isDefault(false).build();

        when(categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(1L, "Fitness", TransactionType.EXPENSE)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);

        CategoryResponse response = categoryService.createCategory(1L, new CategoryRequest("Fitness", TransactionType.EXPENSE));

        assertEquals(5L, response.getId());
        assertEquals("Fitness", response.getName());
        assertFalse(response.isDefault());
    }

    @Test
    void createCategory_Duplicate_ThrowsDuplicateResourceException() {
        when(categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(1L, "Food", TransactionType.EXPENSE)).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> categoryService.createCategory(1L, new CategoryRequest("Food", TransactionType.EXPENSE)));
    }

    @Test
    void deleteCategory_InUse_ThrowsResourceInUseException() {
        User user = User.builder().id(1L).build();
        Category cat = Category.builder().id(10L).user(user).name("Food").type(TransactionType.EXPENSE).build();

        when(categoryRepository.findById(10L)).thenReturn(Optional.of(cat));
        when(transactionRepository.existsByCategoryId(10L)).thenReturn(true);

        assertThrows(ResourceInUseException.class, () -> categoryService.deleteCategory(1L, 10L));
        verify(categoryRepository, never()).delete(any());
    }
}
