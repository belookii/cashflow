package com.promoit.cashflow.infra.dto;

import java.util.List;

/** Полный снимок состояния кошелька. */
public record WalletData(String owner, List<String> incomeCategories, List<String> expenseCategories,
                         List<BudgetData> budgets, List<TransactionData> transactions) {
}
