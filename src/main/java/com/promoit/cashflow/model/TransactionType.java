package com.promoit.cashflow.model;

/** Тип финансовой операции. */
public enum TransactionType {
    INCOME("доход"),
    EXPENSE("расход");

    private final String displayName;

    TransactionType(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static TransactionType fromString(String raw) {
        for (TransactionType type : values()) {
            if (type.name().equalsIgnoreCase(raw)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Неизвестный тип операции: " + raw + ". Допустимо: income, expense");
    }
}
