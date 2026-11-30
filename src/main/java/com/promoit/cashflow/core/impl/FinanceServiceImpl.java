package com.promoit.cashflow.core.impl;

import com.promoit.cashflow.core.FinanceService;
import com.promoit.cashflow.core.InputParser;
import com.promoit.cashflow.core.NotificationService;
import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.core.WalletStore;
import com.promoit.cashflow.model.Budget;
import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.Transaction;
import com.promoit.cashflow.model.TransactionType;
import com.promoit.cashflow.model.Wallet;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/** Операции с финансами текущего пользователя. */
public final class FinanceServiceImpl implements FinanceService {

    private static final double WARNING_RATIO = 0.8;

    private final Session session;
    private final WalletStore walletStore;
    private final NotificationService notifications;

    public FinanceServiceImpl(Session session, WalletStore walletStore, NotificationService notifications) {
        this.session = session;
        this.walletStore = walletStore;
        this.notifications = notifications;
    }

    @Override
    public void addIncome(String category, String amount, String date, String description) {
        Wallet wallet = session.requireWallet();
        Transaction transaction = buildTransaction(TransactionType.INCOME, category, amount, date, description,
                wallet, CategoryType.INCOME);
        wallet.addTransaction(transaction);
        walletStore.save(session.requireLogin(), wallet);
        notifications.info("Доход добавлен: " + transaction.category() + " — " + Money.format(transaction.amount()));
        if (wallet.balance().signum() < 0) {
            notifications.warn("Расходы по-прежнему превышают доходы. Баланс: " + Money.format(wallet.balance()));
        }
    }

    @Override
    public void addExpense(String category, String amount, String date, String description) {
        Wallet wallet = session.requireWallet();
        Transaction transaction = buildTransaction(TransactionType.EXPENSE, category, amount, date, description,
                wallet, CategoryType.EXPENSE);
        wallet.addTransaction(transaction);
        walletStore.save(session.requireLogin(), wallet);
        notifications.info("Расход добавлен: " + transaction.category() + " — " + Money.format(transaction.amount()));
        warnAboutBudget(wallet, transaction.category());
        if (wallet.totalExpense().compareTo(wallet.totalIncome()) > 0) {
            notifications.warn("Внимание: расходы превысили доходы. Баланс: " + Money.format(wallet.balance()));
        }
        if (wallet.balance().signum() <= 0) {
            notifications.warn("Баланс кошелька нулевой или отрицательный: " + Money.format(wallet.balance()));
        }
    }

    @Override
    public void addCategory(CategoryType type, String name) {
        requireWallet().addCategory(type, name);
        persist();
        notifications.info("Категория добавлена [" + type.name().toLowerCase() + "]: " + name.trim());
    }

    @Override
    public void renameCategory(CategoryType type, String oldName, String newName) {
        requireWallet().renameCategory(type, oldName, newName);
        persist();
        notifications.info("Категория переименована: " + oldName.trim() + " -> " + newName.trim());
    }

    @Override
    public void deleteCategory(CategoryType type, String name) {
        requireWallet().deleteCategory(type, name);
        persist();
        notifications.info("Категория удалена: " + name.trim());
    }

    @Override
    public void setBudget(String category, String amount) {
        applyBudget(category, amount, false);
    }

    @Override
    public void updateBudget(String category, String amount) {
        String normalized = category == null ? "" : category.trim();
        if (!requireWallet().budgets().containsKey(normalized)) {
            throw new IllegalArgumentException("Бюджет для категории не найден: " + normalized
                    + ". Используйте budget set");
        }
        applyBudget(category, amount, true);
    }

    @Override
    public void removeBudget(String category) {
        requireWallet().removeBudget(category);
        persist();
        notifications.info("Бюджет удалён: " + category.trim());
    }

    @Override
    public Wallet currentWallet() {
        return session.requireWallet();
    }

    private Transaction buildTransaction(TransactionType type, String category, String amount, String date,
                                         String description, Wallet wallet, CategoryType categoryType) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Не указана категория операции");
        }
        String normalized = category.trim();
        if (!wallet.hasCategory(categoryType, normalized)) {
            throw new IllegalArgumentException("Категория не найдена: " + normalized
                    + ". Доступные категории: " + String.join(", ", wallet.categories(categoryType)));
        }
        BigDecimal parsedAmount = Money.parse(amount);
        LocalDate parsedDate = InputParser.parseDate(date);
        return new Transaction(type, normalized, parsedAmount, parsedDate, description);
    }

    private void applyBudget(String category, String amount, boolean update) {
        Wallet wallet = requireWallet();
        BigDecimal limit = Money.parse(amount);
        wallet.setBudget(category, limit);
        persist();
        notifications.info((update ? "Бюджет обновлён: " : "Бюджет установлен: ")
                + category.trim() + " — " + Money.format(limit));
        warnAboutBudget(wallet, category.trim());
    }

    private void warnAboutBudget(Wallet wallet, String category) {
        Optional<Budget> budget = Optional.ofNullable(wallet.budgets().get(category));
        if (budget.isEmpty()) {
            return;
        }
        BigDecimal limit = budget.get().limit();
        BigDecimal spent = wallet.totalByCategory(TransactionType.EXPENSE, category);
        if (spent.compareTo(limit) > 0) {
            notifications.warn("Превышен бюджет категории '" + category + "': лимит "
                    + Money.format(limit) + ", потрачено " + Money.format(spent)
                    + ", перерасход " + Money.format(spent.subtract(limit)));
        } else if (spent.compareTo(limit) == 0) {
            notifications.warn("Достигнут лимит бюджета категории '" + category + "': "
                    + Money.format(limit));
        } else if (spent.compareTo(limit.multiply(BigDecimal.valueOf(WARNING_RATIO))) >= 0) {
            notifications.warn("Категория '" + category + "': использовано 80% бюджета ("
                    + Money.format(spent) + " из " + Money.format(limit) + ")");
        }
    }

    private Wallet requireWallet() {
        return session.requireWallet();
    }

    private void persist() {
        walletStore.save(session.requireLogin(), requireWallet());
    }
}
