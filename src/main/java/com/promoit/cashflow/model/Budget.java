package com.promoit.cashflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Лимит расходов на категорию. */
public final class Budget {

    private final String category;
    private final BigDecimal limit;

    public Budget(String category, BigDecimal limit) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Не указана категория бюджета");
        }
        if (limit == null || limit.signum() <= 0) {
            throw new IllegalArgumentException("Лимит бюджета должен быть положительным");
        }
        this.category = category.trim();
        this.limit = limit.setScale(2, RoundingMode.HALF_UP);
        if (this.limit.signum() <= 0) {
            throw new IllegalArgumentException("Лимит бюджета слишком мал: минимум 0.01");
        }
    }

    public String category() {
        return category;
    }

    public BigDecimal limit() {
        return limit;
    }

    public Budget withLimit(BigDecimal newLimit) {
        return new Budget(category, newLimit);
    }
}
