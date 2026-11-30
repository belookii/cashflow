package com.promoit.cashflow.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WalletTest {

    @Test
    void balanceIsIncomeMinusExpense() {
        Wallet wallet = new Wallet("user");
        wallet.addTransaction(transaction(TransactionType.INCOME, "Зарплата", "20000"));
        wallet.addTransaction(transaction(TransactionType.INCOME, "Зарплата", "40000"));
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Еда", "300"));

        assertEquals(Money.parse("59700"), wallet.balance());
        assertEquals(Money.parse("60000"), wallet.totalIncome());
        assertEquals(Money.parse("300"), wallet.totalExpense());
    }

    @Test
    void totalsAreCalculatedForSeveralCategories() {
        Wallet wallet = new Wallet("user");
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Еда", "300"));
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Такси", "1500"));
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Развлечения", "3000"));

        assertEquals(Money.parse("1800"), wallet.totalByCategories(TransactionType.EXPENSE,
                Set.of("Еда", "Такси")));
        assertEquals(Money.parse("300"), wallet.totalByCategory(TransactionType.EXPENSE, "Еда"));
    }

    @Test
    void budgetStatusShowsRemainingLimit() {
        Wallet wallet = new Wallet("user");
        wallet.setBudget("Еда", Money.parse("4000"));
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Еда", "4300"));

        BudgetStatus status = wallet.budgetStatuses().get(0);
        assertEquals(Money.parse("4000"), status.limit());
        assertEquals(Money.parse("4300"), status.spent());
        assertEquals(new BigDecimal("-300.00"), status.remaining());
    }

    @Test
    void renameCategoryUpdatesTransactionsAndBudget() {
        Wallet wallet = new Wallet("user");
        wallet.setBudget("Еда", Money.parse("4000"));
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Еда", "300"));

        wallet.renameCategory(CategoryType.EXPENSE, "Еда", "Продукты");

        assertFalse(wallet.hasCategory(CategoryType.EXPENSE, "Еда"));
        assertTrue(wallet.hasCategory(CategoryType.EXPENSE, "Продукты"));
        assertTrue(wallet.budgets().containsKey("Продукты"));
        assertEquals("Продукты", wallet.transactions().get(0).category());
    }

    @Test
    void categoryOperationsRespectCategoryType() {
        Wallet wallet = new Wallet("user");
        wallet.addTransaction(transaction(TransactionType.INCOME, "Прочее", "100"));
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Прочее", "200"));

        wallet.renameCategory(CategoryType.EXPENSE, "Прочее", "Разное");

        assertTrue(wallet.hasCategory(CategoryType.INCOME, "Прочее"));
        assertFalse(wallet.hasCategory(CategoryType.EXPENSE, "Прочее"));
        assertEquals("Прочее", wallet.transactions().get(0).category());
        assertEquals("Разное", wallet.transactions().get(1).category());
        assertThrows(IllegalArgumentException.class,
                () -> wallet.deleteCategory(CategoryType.INCOME, "Прочее"));
    }

    @Test
    void categoryWithTransactionsCannotBeDeleted() {
        Wallet wallet = new Wallet("user");
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Еда", "300"));

        assertThrows(IllegalArgumentException.class,
                () -> wallet.deleteCategory(CategoryType.EXPENSE, "Еда"));
    }

    @Test
    void walletCanBeRestoredWithoutCategories() {
        Wallet wallet = new Wallet("user");
        wallet.replaceData(Set.of(), Set.of(), Map.of(), List.of());

        assertTrue(wallet.categories(CategoryType.INCOME).isEmpty());
        assertTrue(wallet.categories(CategoryType.EXPENSE).isEmpty());
        assertEquals(Money.zero(), wallet.balance());
    }

    @Test
    void duplicateCategoryIsRejected() {
        Wallet wallet = new Wallet("user");
        assertThrows(IllegalArgumentException.class,
                () -> wallet.addCategory(CategoryType.EXPENSE, "Еда"));
    }

    @Test
    void summaryGroupsIncomeAndExpenseByCategory() {
        Wallet wallet = new Wallet("user");
        wallet.addTransaction(transaction(TransactionType.INCOME, "Зарплата", "20000"));
        wallet.addTransaction(transaction(TransactionType.INCOME, "Бонус", "3000"));
        wallet.addTransaction(transaction(TransactionType.EXPENSE, "Еда", "300"));

        Summary summary = wallet.summary(ReportFilter.all());
        assertEquals(Money.parse("23000"), summary.income());
        assertEquals(Money.parse("300"), summary.expense());
        assertEquals(List.of("Бонус", "Зарплата"), List.copyOf(summary.incomeByCategory().keySet()));
    }

    private Transaction transaction(TransactionType type, String category, String amount) {
        return new Transaction(type, category, Money.parse(amount), LocalDate.of(2026, 11, 30), "");
    }
}
