package com.promoit.cashflow.core.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.ReportFilter;
import com.promoit.cashflow.model.Summary;
import com.promoit.cashflow.model.Transaction;
import com.promoit.cashflow.model.TransactionType;
import com.promoit.cashflow.model.User;
import com.promoit.cashflow.support.InMemoryWalletStore;
import com.promoit.cashflow.support.RecordingNotifications;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReportServiceImplTest {

    private Session session;
    private RecordingNotifications notifications;
    private ReportServiceImpl service;

    @BeforeEach
    void setUp() {
        session = new Session();
        notifications = new RecordingNotifications();
        InMemoryWalletStore wallets = new InMemoryWalletStore();
        session.login(new User("alice", "salt", "hash"), wallets.load("alice"));
        service = new ReportServiceImpl(session, notifications);
    }

    @Test
    void calculatesTotalIncomeAndExpense() {
        addIncome("Зарплата", "60000", LocalDate.of(2026, 11, 1));
        addExpense("Еда", "800", LocalDate.of(2026, 11, 2));
        addExpense("Развлечения", "3000", LocalDate.of(2026, 11, 3));

        Summary summary = service.summary(ReportFilter.all());
        assertEquals(Money.parse("60000"), summary.income());
        assertEquals(Money.parse("3800"), summary.expense());
        assertEquals(Money.parse("56200"), summary.balance());
    }

    @Test
    void calculatesSeveralSelectedCategories() {
        addExpense("Еда", "300", LocalDate.of(2026, 11, 2));
        addExpense("Такси", "1500", LocalDate.of(2026, 11, 3));
        addExpense("Развлечения", "3000", LocalDate.of(2026, 11, 4));

        Summary summary = service.summary(new ReportFilter(null, null, Set.of(TransactionType.EXPENSE),
                Set.of("Еда", "Такси")));
        assertEquals(Money.parse("1800"), summary.expense());
        assertEquals(2, summary.expenseByCategory().size());
    }

    @Test
    void calculatesSelectedPeriod() {
        addIncome("Зарплата", "1000", LocalDate.of(2026, 10, 31));
        addIncome("Зарплата", "2000", LocalDate.of(2026, 11, 1));

        Summary summary = service.summary(new ReportFilter(LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30), Set.of(), Set.of()));
        assertEquals(Money.parse("2000"), summary.income());
    }

    @Test
    void notifiesAboutUnknownCategoryAndEmptySelection() {
        addIncome("Зарплата", "1000", LocalDate.of(2026, 11, 1));

        service.summary(new ReportFilter(null, null, Set.of(), Set.of("Неизвестная")));

        assertTrue(notifications.containsWarning("Категория не найдена: Неизвестная"));
        assertTrue(notifications.containsInfo("Нет операций"));
    }

    @Test
    void notifiesWhenCategoryDoesNotMatchSelectedType() {
        addIncome("Зарплата", "1000", LocalDate.of(2026, 11, 1));

        service.summary(new ReportFilter(null, null, Set.of(TransactionType.EXPENSE), Set.of("Зарплата")));

        assertTrue(notifications.containsWarning("Категория не найдена: Зарплата"));
    }

    @Test
    void budgetStatusContainsNegativeRemainingLimit() {
        session.wallet().setBudget("Еда", Money.parse("500"));
        addExpense("Еда", "700", LocalDate.of(2026, 11, 1));

        assertEquals(1, service.budgetStatuses().size());
        assertEquals(new BigDecimal("-200.00"), service.budgetStatuses().get(0).remaining());
    }

    private void addIncome(String category, String amount, LocalDate date) {
        session.wallet().addTransaction(new Transaction(TransactionType.INCOME, category,
                Money.parse(amount), date, ""));
    }

    private void addExpense(String category, String amount, LocalDate date) {
        session.wallet().addTransaction(new Transaction(TransactionType.EXPENSE, category,
                Money.parse(amount), date, ""));
    }
}
