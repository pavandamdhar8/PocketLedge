package com.spendwise.config;

import com.spendwise.entity.Budget;
import com.spendwise.entity.Category;
import com.spendwise.entity.Transaction;
import com.spendwise.entity.User;
import com.spendwise.enums.Role;
import com.spendwise.enums.TransactionType;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.repository.UserRepository;
import com.spendwise.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Development-only seed loader that populates a demo user, categories, transactions,
 * and monthly budgets when APP_SEED_ENABLED=true and DEMO_USER_PASSWORD is provided.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final CategoryService categoryService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.demo-email:demo@spendwise.app}")
    private String demoEmail;

    @Value("${app.seed.demo-password:}")
    private String demoPassword;

    @Override
    @Transactional
    public void run(String... args) {
        if (!StringUtils.hasText(demoPassword)) {
            log.warn("APP_SEED_ENABLED is true, but DEMO_USER_PASSWORD is empty. Skipping demo data seeding.");
            return;
        }

        String normalizedEmail = demoEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.info("Demo user '{}' already exists. Skipping seed.", normalizedEmail);
            return;
        }

        User demoUser = User.builder()
                .name("Aarav Sharma")
                .email(normalizedEmail)
                .password(passwordEncoder.encode(demoPassword))
                .role(Role.USER)
                .build();
        demoUser = userRepository.save(demoUser);

        categoryService.seedDefaultCategoriesForUser(demoUser);
        Map<String, Category> categories = categoryRepository.findByUserIdOrderByTypeAscNameAsc(demoUser.getId())
                .stream()
                .collect(Collectors.toMap(
                        c -> c.getType().name() + ":" + c.getName(),
                        Function.identity()
                ));

        YearMonth current = YearMonth.now();
        YearMonth prev1 = current.minusMonths(1);
        YearMonth prev2 = current.minusMonths(2);
        YearMonth prev3 = current.minusMonths(3);

        List<Transaction> transactions = List.of(
                // 3 months ago
                buildTx(demoUser, categories.get("INCOME:Salary"), TransactionType.INCOME, "75000.00", "Monthly Salary", prev3.atDay(1)),
                buildTx(demoUser, categories.get("EXPENSE:Bills"), TransactionType.EXPENSE, "14500.00", "Rent & Utilities", prev3.atDay(4)),
                buildTx(demoUser, categories.get("EXPENSE:Food"), TransactionType.EXPENSE, "6200.00", "Groceries & Dining", prev3.atDay(12)),
                buildTx(demoUser, categories.get("EXPENSE:Travel"), TransactionType.EXPENSE, "3100.00", "Metro & Cab Commute", prev3.atDay(18)),

                // 2 months ago
                buildTx(demoUser, categories.get("INCOME:Salary"), TransactionType.INCOME, "75000.00", "Monthly Salary", prev2.atDay(1)),
                buildTx(demoUser, categories.get("INCOME:Freelance"), TransactionType.INCOME, "12000.00", "Spring Boot API Consulting", prev2.atDay(15)),
                buildTx(demoUser, categories.get("EXPENSE:Bills"), TransactionType.EXPENSE, "14800.00", "Rent, Internet & Electricity", prev2.atDay(5)),
                buildTx(demoUser, categories.get("EXPENSE:Food"), TransactionType.EXPENSE, "5400.00", "Monthly Groceries", prev2.atDay(10)),
                buildTx(demoUser, categories.get("EXPENSE:Shopping"), TransactionType.EXPENSE, "4800.00", "Work Desk Accessories", prev2.atDay(20)),

                // Last month
                buildTx(demoUser, categories.get("INCOME:Salary"), TransactionType.INCOME, "75000.00", "Monthly Salary", prev1.atDay(1)),
                buildTx(demoUser, categories.get("EXPENSE:Bills"), TransactionType.EXPENSE, "15200.00", "Apartment Rent & Utilities", prev1.atDay(4)),
                buildTx(demoUser, categories.get("EXPENSE:Food"), TransactionType.EXPENSE, "5900.00", "Food & Weekend Dinner", prev1.atDay(9)),
                buildTx(demoUser, categories.get("EXPENSE:Education"), TransactionType.EXPENSE, "3500.00", "Java & Cloud Certification", prev1.atDay(14)),
                buildTx(demoUser, categories.get("EXPENSE:Entertainment"), TransactionType.EXPENSE, "2200.00", "Streaming & Cinema", prev1.atDay(21)),

                // Current month
                buildTx(demoUser, categories.get("INCOME:Salary"), TransactionType.INCOME, "78000.00", "Monthly Salary", current.atDay(1)),
                buildTx(demoUser, categories.get("INCOME:Freelance"), TransactionType.INCOME, "15000.00", "Portfolio Website Build", safeDay(current, 6)),
                buildTx(demoUser, categories.get("EXPENSE:Bills"), TransactionType.EXPENSE, "15000.00", "Rent & Broadband", safeDay(current, 3)),
                buildTx(demoUser, categories.get("EXPENSE:Food"), TransactionType.EXPENSE, "4200.00", "Supermarket & Lunch", safeDay(current, 5)),
                buildTx(demoUser, categories.get("EXPENSE:Travel"), TransactionType.EXPENSE, "2800.00", "Intercity Train & Metro", safeDay(current, 8)),
                buildTx(demoUser, categories.get("EXPENSE:Shopping"), TransactionType.EXPENSE, "5600.00", "Running Shoes & Apparel", safeDay(current, 10)),
                buildTx(demoUser, categories.get("EXPENSE:Health"), TransactionType.EXPENSE, "1800.00", "Pharmacy & Gym", safeDay(current, 11)),
                buildTx(demoUser, categories.get("EXPENSE:Entertainment"), TransactionType.EXPENSE, "1400.00", "Concert & Subscriptions", safeDay(current, 12))
        );
        transactionRepository.saveAll(transactions);

        List<Budget> budgets = List.of(
                buildBudget(demoUser, categories.get("EXPENSE:Food"), "6000.00", current),
                buildBudget(demoUser, categories.get("EXPENSE:Travel"), "3500.00", current),
                buildBudget(demoUser, categories.get("EXPENSE:Shopping"), "5000.00", current),
                buildBudget(demoUser, categories.get("EXPENSE:Bills"), "16000.00", current),
                buildBudget(demoUser, categories.get("EXPENSE:Entertainment"), "3000.00", current)
        );
        budgetRepository.saveAll(budgets);

        log.info("Seeded demo data for development user '{}'.", normalizedEmail);
    }

    private LocalDate safeDay(YearMonth ym, int day) {
        return ym.atDay(Math.min(day, ym.lengthOfMonth()));
    }

    private Transaction buildTx(
            User user,
            Category category,
            TransactionType type,
            String amount,
            String description,
            LocalDate date) {
        return Transaction.builder()
                .user(user)
                .category(category)
                .type(type)
                .amount(new BigDecimal(amount))
                .description(description)
                .transactionDate(date)
                .build();
    }

    private Budget buildBudget(User user, Category category, String amount, YearMonth ym) {
        return Budget.builder()
                .user(user)
                .category(category)
                .amount(new BigDecimal(amount))
                .month(ym.getMonthValue())
                .year(ym.getYear())
                .build();
    }
}
