package com.promoit.cashflow.model;

import java.math.BigDecimal;

/** Текущее состояние бюджета категории. */
public record BudgetStatus(String category, BigDecimal limit, BigDecimal spent, BigDecimal remaining) {
}
