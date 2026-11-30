package com.promoit.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Кошелёк пользователя: категории, бюджеты и все операции. */
public final class Wallet {

    private static final List<String> DEFAULT_EXPENSE_CATEGORIES =
            List.of("Еда", "Развлечения", "Коммунальные услуги", "Такси", "Прочее");
    private static final List<String> DEFAULT_INCOME_CATEGORIES =
            List.of("Зарплата", "Бонус", "Прочее");

    private final String ownerLogin;
    private final Set<String> incomeCategories = new LinkedHashSet<>();
    private final Set<String> expenseCategories = new LinkedHashSet<>();
    private final Map<String, Budget> budgets = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    public Wallet(String ownerLogin) {
        if (ownerLogin == null || ownerLogin.isBlank()) {
            throw new IllegalArgumentException("Кошелёк должен быть привязан к пользователю");
        }
        this.ownerLogin = ownerLogin.trim();
        this.incomeCategories.addAll(DEFAULT_INCOME_CATEGORIES);
        this.expenseCategories.addAll(DEFAULT_EXPENSE_CATEGORIES);
    }

    public String ownerLogin() {
        return ownerLogin;
    }

    public Set<String> categories(CategoryType type) {
        return type == CategoryType.INCOME
                ? Collections.unmodifiableSet(incomeCategories)
                : Collections.unmodifiableSet(expenseCategories);
    }

    public Set<String> allCategories() {
        Set<String> result = new LinkedHashSet<>(incomeCategories);
        result.addAll(expenseCategories);
        return result;
    }

    public List<Transaction> transactions() {
        return Collections.unmodifiableList(transactions);
    }

    public Map<String, Budget> budgets() {
        return Collections.unmodifiableMap(budgets);
    }

    public void addCategory(CategoryType type, String name) {
        String normalized = requireCategoryName(name);
        Set<String> target = categorySet(type);
        if (target.contains(normalized)) {
            throw new IllegalArgumentException("Категория уже существует: " + normalized);
        }
        target.add(normalized);
    }

    public boolean hasCategory(CategoryType type, String name) {
        return name != null && categorySet(type).contains(name.trim());
    }

    public void renameCategory(CategoryType type, String oldName, String newName) {
        String source = requireCategoryName(oldName);
        String target = requireCategoryName(newName);
        Set<String> set = categorySet(type);
        if (!set.contains(source)) {
            throw new IllegalArgumentException("Категория не найдена: " + source);
        }
        if (!source.equals(target) && set.contains(target)) {
            throw new IllegalArgumentException("Категория уже существует: " + target);
        }
        set.remove(source);
        set.add(target);
        TransactionType transactionType = type == CategoryType.INCOME
                ? TransactionType.INCOME : TransactionType.EXPENSE;
        for (int index = 0; index < transactions.size(); index++) {
            Transaction transaction = transactions.get(index);
            if (transaction.type() == transactionType && transaction.category().equals(source)) {
                transactions.set(index, new Transaction(transaction.id(), transaction.type(), target,
                        transaction.amount(), transaction.date(), transaction.description()));
            }
        }
        if (type == CategoryType.EXPENSE && budgets.containsKey(source)) {
            budgets.put(target, new Budget(target, budgets.remove(source).limit()));
        }
    }

    public void deleteCategory(CategoryType type, String name) {
        String normalized = requireCategoryName(name);
        Set<String> set = categorySet(type);
        if (!set.contains(normalized)) {
            throw new IllegalArgumentException("Категория не найдена: " + normalized);
        }
        TransactionType transactionType = type == CategoryType.INCOME
                ? TransactionType.INCOME : TransactionType.EXPENSE;
        boolean used = transactions.stream().anyMatch(transaction ->
                transaction.type() == transactionType && transaction.category().equals(normalized));
        if (used) {
            throw new IllegalArgumentException("Нельзя удалить категорию, по которой есть операции: " + normalized);
        }
        if (type == CategoryType.EXPENSE && budgets.containsKey(normalized)) {
            throw new IllegalArgumentException("Сначала удалите бюджет категории: " + normalized);
        }
        set.remove(normalized);
    }

    public void setBudget(String category, BigDecimal limit) {
        String normalized = requireCategoryName(category);
        if (!expenseCategories.contains(normalized)) {
            throw new IllegalArgumentException("Категория расхода не найдена: " + normalized);
        }
        budgets.put(normalized, new Budget(normalized, limit));
    }

    public void removeBudget(String category) {
        String normalized = requireCategoryName(category);
        if (budgets.remove(normalized) == null) {
            throw new IllegalArgumentException("Бюджет для категории не найден: " + normalized);
        }
    }

    public void addTransaction(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Операция не указана");
        }
        transactions.add(transaction);
    }

    public void replaceData(Set<String> newIncomeCategories, Set<String> newExpenseCategories,
                            Map<String, Budget> newBudgets, List<Transaction> newTransactions) {
        if (newIncomeCategories == null || newExpenseCategories == null
                || newTransactions == null || newBudgets == null) {
            throw new IllegalArgumentException("Некорректные данные кошелька");
        }
        for (Transaction transaction : newTransactions) {
            CategoryType type = transaction.type() == TransactionType.INCOME
                    ? CategoryType.INCOME : CategoryType.EXPENSE;
            Set<String> expected = type == CategoryType.INCOME ? newIncomeCategories : newExpenseCategories;
            if (!expected.contains(transaction.category())) {
                throw new IllegalArgumentException("Тип операции не соответствует категории: "
                        + transaction.category());
            }
        }
        for (String category : newBudgets.keySet()) {
            if (!newExpenseCategories.contains(category)) {
                throw new IllegalArgumentException("Бюджет ссылается на неизвестную категорию расхода: "
                        + category);
            }
        }
        incomeCategories.clear();
        incomeCategories.addAll(newIncomeCategories);
        expenseCategories.clear();
        expenseCategories.addAll(newExpenseCategories);
        budgets.clear();
        budgets.putAll(newBudgets);
        transactions.clear();
        transactions.addAll(newTransactions);
    }

    public BigDecimal balance() {
        return totalIncome().subtract(totalExpense()).setScale(2);
    }

    public BigDecimal totalIncome() {
        return sum(TransactionType.INCOME, null, null, null);
    }

    public BigDecimal totalExpense() {
        return sum(TransactionType.EXPENSE, null, null, null);
    }

    public BigDecimal totalByCategory(TransactionType type, String category) {
        return sum(type, Set.of(category), null, null);
    }

    public BigDecimal totalByCategories(TransactionType type, Set<String> categories) {
        return sum(type, categories, null, null);
    }

    public BigDecimal totalForPeriod(TransactionType type, LocalDate from, LocalDate to) {
        return sum(type, null, from, to);
    }

    public Summary summary(ReportFilter filter) {
        Map<String, BigDecimal> incomeByCategory = group(TransactionType.INCOME, filter);
        Map<String, BigDecimal> expenseByCategory = group(TransactionType.EXPENSE, filter);
        BigDecimal income = sumValues(incomeByCategory);
        BigDecimal expense = sumValues(expenseByCategory);
        return new Summary(income, expense, income.subtract(expense).setScale(2),
                incomeByCategory, expenseByCategory);
    }

    public List<BudgetStatus> budgetStatuses() {
        List<BudgetStatus> result = new ArrayList<>();
        for (Budget budget : budgets.values()) {
            BigDecimal spent = totalByCategory(TransactionType.EXPENSE, budget.category());
            result.add(new BudgetStatus(budget.category(), budget.limit(), spent,
                    budget.limit().subtract(spent).setScale(2)));
        }
        return result;
    }

    private BigDecimal sum(TransactionType type, Set<String> categories, LocalDate from, LocalDate to) {
        BigDecimal result = Money.zero();
        for (Transaction transaction : transactions) {
            if (transaction.type() != type) {
                continue;
            }
            if (categories != null && !categories.contains(transaction.category())) {
                continue;
            }
            if (from != null && transaction.date().isBefore(from)) {
                continue;
            }
            if (to != null && transaction.date().isAfter(to)) {
                continue;
            }
            result = result.add(transaction.amount());
        }
        return result.setScale(2);
    }

    private Map<String, BigDecimal> group(TransactionType type, ReportFilter filter) {
        Map<String, BigDecimal> result = new TreeMap<>();
        for (Transaction transaction : transactions) {
            if (transaction.type() == type && filter.matches(transaction)) {
                result.merge(transaction.category(), transaction.amount(), BigDecimal::add);
            }
        }
        result.replaceAll((category, amount) -> amount.setScale(2));
        return result;
    }

    private BigDecimal sumValues(Map<String, BigDecimal> values) {
        BigDecimal result = Money.zero();
        for (BigDecimal value : values.values()) {
            result = result.add(value);
        }
        return result.setScale(2);
    }

    private Set<String> categorySet(CategoryType type) {
        return type == CategoryType.INCOME ? incomeCategories : expenseCategories;
    }

    private String requireCategoryName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название категории не может быть пустым");
        }
        String normalized = name.trim();
        if (normalized.length() > 50) {
            throw new IllegalArgumentException("Название категории слишком длинное (максимум 50 символов)");
        }
        return normalized;
    }
}
