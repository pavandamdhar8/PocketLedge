package com.spendwise.repository;

import com.spendwise.entity.Budget;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    @EntityGraph(attributePaths = {"category"})
    List<Budget> findByUserIdAndMonthAndYearOrderByCategoryNameAsc(Long userId, Integer month, Integer year);

    @EntityGraph(attributePaths = {"category"})
    List<Budget> findByUserIdOrderByYearDescMonthDescCategoryNameAsc(Long userId);

    @EntityGraph(attributePaths = {"category"})
    Optional<Budget> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndCategoryIdAndMonthAndYear(Long userId, Long categoryId, Integer month, Integer year);

    boolean existsByCategoryId(Long categoryId);
}
