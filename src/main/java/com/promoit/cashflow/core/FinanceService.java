package com.promoit.cashflow.core;

import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.Wallet;

/** Операции с доходами, расходами, категориями и бюджетами текущего пользователя. */
public interface FinanceService {

    void addIncome(String category, String amount, String date, String description);

    void addExpense(String category, String amount, String date, String description);

    void addCategory(CategoryType type, String name);

    void renameCategory(CategoryType type, String oldName, String newName);

    void deleteCategory(CategoryType type, String name);

    void setBudget(String category, String amount);

    void updateBudget(String category, String amount);

    void removeBudget(String category);

    Wallet currentWallet();
}
