package com.promoit.cashflow.model;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

/** Условия выбора операций для подсчёта статистики. */
public final class ReportFilter {

    private final LocalDate from;
    private final LocalDate to;
    private final Set<TransactionType> types;
    private final Set<String> categories;

    public ReportFilter(LocalDate from, LocalDate to, Set<TransactionType> types, Set<String> categories) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("Начало периода позже его окончания");
        }
        this.from = from;
        this.to = to;
        this.types = types == null || types.isEmpty()
                ? Set.of(TransactionType.values())
                : Set.copyOf(types);
        Set<String> normalized = new LinkedHashSet<>();
        if (categories != null) {
            for (String category : categories) {
                if (category != null && !category.isBlank()) {
                    normalized.add(category.trim());
                }
            }
        }
        this.categories = Set.copyOf(normalized);
    }

    public static ReportFilter all() {
        return new ReportFilter(null, null, Set.of(), Set.of());
    }

    public LocalDate from() {
        return from;
    }

    public LocalDate to() {
        return to;
    }

    public Set<TransactionType> types() {
        return types;
    }

    public Set<String> categories() {
        return categories;
    }

    public boolean matches(Transaction transaction) {
        boolean dateMatches = from == null || !transaction.date().isBefore(from);
        boolean endMatches = to == null || !transaction.date().isAfter(to);
        return dateMatches && endMatches
                && types.contains(transaction.type())
                && (categories.isEmpty() || categories.contains(transaction.category()));
    }
}
