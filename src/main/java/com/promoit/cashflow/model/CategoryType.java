package com.promoit.cashflow.model;

/** Тип категории: категория доходов или категория расходов. */
public enum CategoryType {
    INCOME,
    EXPENSE;

    public static CategoryType fromString(String raw) {
        for (CategoryType type : values()) {
            if (type.name().equalsIgnoreCase(raw)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Неизвестный тип категории: " + raw + ". Допустимо: income, expense");
    }
}
