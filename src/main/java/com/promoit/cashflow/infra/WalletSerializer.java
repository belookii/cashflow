package com.promoit.cashflow.infra;

import com.promoit.cashflow.core.InputParser;
import com.promoit.cashflow.infra.dto.BudgetData;
import com.promoit.cashflow.infra.dto.TransactionData;
import com.promoit.cashflow.infra.dto.WalletData;
import com.promoit.cashflow.model.Budget;
import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.Transaction;
import com.promoit.cashflow.model.TransactionType;
import com.promoit.cashflow.model.Wallet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Преобразование кошелька в снимок и обратно. */
public final class WalletSerializer {

    private WalletSerializer() {
    }

    public static WalletData toData(Wallet wallet) {
        List<BudgetData> budgets = new ArrayList<>();
        for (Budget budget : wallet.budgets().values()) {
            budgets.add(new BudgetData(budget.category(), budget.limit().toPlainString()));
        }
        List<TransactionData> transactions = new ArrayList<>();
        for (Transaction transaction : wallet.transactions()) {
            transactions.add(new TransactionData(transaction.id().toString(), transaction.type().name(),
                    transaction.category(), transaction.amount().toPlainString(), transaction.date().toString(),
                    transaction.description()));
        }
        return new WalletData(wallet.ownerLogin(), new ArrayList<>(wallet.categories(CategoryType.INCOME)),
                new ArrayList<>(wallet.categories(CategoryType.EXPENSE)), budgets, transactions);
    }

    public static Wallet fromData(WalletData data) {
        if (data == null || data.owner() == null || data.owner().isBlank()) {
            throw new IllegalArgumentException("Некорректный файл кошелька: отсутствует владелец");
        }
        Wallet wallet = new Wallet(data.owner());
        Set<String> income = copy(data.incomeCategories());
        Set<String> expense = copy(data.expenseCategories());
        Map<String, Budget> budgets = new LinkedHashMap<>();
        if (data.budgets() != null) {
            for (BudgetData item : data.budgets()) {
                if (item == null) {
                    continue;
                }
                budgets.put(item.category(), new Budget(item.category(), Money.parse(item.amount())));
            }
        }
        List<Transaction> transactions = new ArrayList<>();
        if (data.transactions() != null) {
            for (TransactionData item : data.transactions()) {
                if (item == null) {
                    continue;
                }
                transactions.add(toTransaction(item));
            }
        }
        wallet.replaceData(income, expense, budgets, transactions);
        return wallet;
    }

    static Transaction toTransaction(TransactionData item) {
        UUID id = null;
        if (item.id() != null && !item.id().isBlank()) {
            try {
                id = UUID.fromString(item.id());
            } catch (IllegalArgumentException exception) {
                id = null;
            }
        }
        return new Transaction(id == null ? UUID.randomUUID() : id,
                TransactionType.fromString(item.type()), item.category(), Money.parse(item.amount()),
                InputParser.parseDate(item.date()), item.description());
    }

    private static Set<String> copy(List<String> values) {
        Set<String> result = new LinkedHashSet<>();
        if (values != null) {
            for (String value : values) {
                if (value != null && !value.isBlank()) {
                    result.add(value.trim());
                }
            }
        }
        return result;
    }
}
