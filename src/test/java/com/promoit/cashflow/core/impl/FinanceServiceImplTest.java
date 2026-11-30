package com.promoit.cashflow.core.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.User;
import com.promoit.cashflow.support.InMemoryWalletStore;
import com.promoit.cashflow.support.RecordingNotifications;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FinanceServiceImplTest {

    private Session session;
    private InMemoryWalletStore wallets;
    private RecordingNotifications notifications;
    private FinanceServiceImpl service;

    @BeforeEach
    void setUp() {
        session = new Session();
        wallets = new InMemoryWalletStore();
        notifications = new RecordingNotifications();
        service = new FinanceServiceImpl(session, wallets, notifications);
        session.login(new User("alice", "salt", "hash"), wallets.load("alice"));
    }

    @Test
    void addsIncomeAndExpenseAndUpdatesBalance() {
        service.addIncome("Зарплата", "20000", "2026-11-01", "ноябрь");
        service.addExpense("Еда", "300", null, "");

        assertEquals(Money.parse("19700"), service.currentWallet().balance());
        assertEquals(2, service.currentWallet().transactions().size());
        assertEquals(LocalDate.of(2026, 11, 1), service.currentWallet().transactions().get(0).date());
        assertEquals("ноябрь", service.currentWallet().transactions().get(0).description());
    }

    @Test
    void rejectsUnknownCategory() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.addExpense("Неизвестная", "100", null, ""));

        assertTrue(exception.getMessage().contains("Категория не найдена"));
        assertTrue(service.currentWallet().transactions().isEmpty());
    }

    @Test
    void rejectsInvalidAmount() {
        assertThrows(IllegalArgumentException.class, () -> service.addIncome("Зарплата", "-10", null, ""));
        assertThrows(IllegalArgumentException.class, () -> service.addExpense("Еда", "abc", null, ""));
    }

    @Test
    void rejectsInvalidDate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.addExpense("Еда", "100", "30.11.2026", ""));
    }

    @Test
    void warnsWhenBudgetIsExceeded() {
        service.setBudget("Еда", "500");
        service.addExpense("Еда", "600", null, "");

        assertTrue(notifications.containsWarning("Превышен бюджет категории"));
        assertEquals(new BigDecimal("-100.00"), service.currentWallet().budgetStatuses().get(0).remaining());
    }

    @Test
    void warnsWhenBudgetLimitIsReached() {
        service.setBudget("Еда", "1000");
        service.addExpense("Еда", "1000", null, "");

        assertTrue(notifications.containsWarning("Достигнут лимит бюджета категории 'Еда'"));
    }

    @Test
    void warnsAtEightyPercentOfBudget() {
        service.setBudget("Еда", "1000");
        service.addExpense("Еда", "800", null, "");

        assertTrue(notifications.containsWarning("80% бюджета"));
    }

    @Test
    void warnsWhenExpensesExceedIncome() {
        service.addIncome("Зарплата", "100", null, "");
        service.addExpense("Еда", "300", null, "");

        assertTrue(notifications.containsWarning("расходы превысили доходы"));
        assertTrue(notifications.containsWarning("Баланс кошелька нулевой или отрицательный"));
    }

    @Test
    void managesCategories() {
        service.addCategory(CategoryType.EXPENSE, "Авто");
        assertTrue(service.currentWallet().hasCategory(CategoryType.EXPENSE, "Авто"));

        service.renameCategory(CategoryType.EXPENSE, "Авто", "Транспорт");
        assertFalse(service.currentWallet().hasCategory(CategoryType.EXPENSE, "Авто"));
        assertTrue(service.currentWallet().hasCategory(CategoryType.EXPENSE, "Транспорт"));

        service.deleteCategory(CategoryType.EXPENSE, "Транспорт");
        assertFalse(service.currentWallet().hasCategory(CategoryType.EXPENSE, "Транспорт"));
    }

    @Test
    void setsUpdatesAndRemovesBudget() {
        service.setBudget("Еда", "1000");
        service.updateBudget("Еда", "2000");
        assertEquals(Money.parse("2000"), service.currentWallet().budgets().get("Еда").limit());

        service.removeBudget("Еда");
        assertTrue(service.currentWallet().budgets().isEmpty());
    }

    @Test
    void editRequiresExistingBudget() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.updateBudget("Еда", "1000"));

        assertTrue(exception.getMessage().contains("Используйте budget set"));
        assertTrue(service.currentWallet().budgets().isEmpty());
    }

    @Test
    void rejectsBudgetForIncomeCategory() {
        assertThrows(IllegalArgumentException.class, () -> service.setBudget("Зарплата", "1000"));
    }
}
