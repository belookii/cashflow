package com.promoit.cashflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

/** Одна финансовая операция: доход или расход. */
public final class Transaction {

    private final UUID id;
    private final TransactionType type;
    private final String category;
    private final BigDecimal amount;
    private final LocalDate date;
    private final String description;

    public Transaction(TransactionType type, String category, BigDecimal amount, LocalDate date, String description) {
        this(UUID.randomUUID(), type, category, amount, date, description);
    }

    public Transaction(UUID id, TransactionType type, String category, BigDecimal amount,
                       LocalDate date, String description) {
        if (id == null) {
            throw new IllegalArgumentException("Не указан идентификатор операции");
        }
        if (type == null) {
            throw new IllegalArgumentException("Не указан тип операции");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Не указана категория операции");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Сумма операции должна быть положительной");
        }
        if (date == null) {
            throw new IllegalArgumentException("Не указана дата операции");
        }
        this.id = id;
        this.type = type;
        this.category = category.trim();
        this.amount = amount.setScale(2, RoundingMode.HALF_UP);
        this.date = date;
        this.description = description == null ? "" : description.trim();
    }

    public UUID id() {
        return id;
    }

    public TransactionType type() {
        return type;
    }

    public String category() {
        return category;
    }

    public BigDecimal amount() {
        return amount;
    }

    public LocalDate date() {
        return date;
    }

    public String description() {
        return description;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Transaction that)) {
            return false;
        }
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
