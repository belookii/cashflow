package com.promoit.cashflow.model;

import java.math.BigDecimal;
import java.util.Map;

/** Итоги подсчёта операций. */
public record Summary(BigDecimal income, BigDecimal expense, BigDecimal balance,
                      Map<String, BigDecimal> incomeByCategory,
                      Map<String, BigDecimal> expenseByCategory) {
}
