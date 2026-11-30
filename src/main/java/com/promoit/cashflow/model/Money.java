package com.promoit.cashflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Утилита для разбора и форматирования денежных сумм. */
public final class Money {

    private static final DecimalFormat FORMAT = createFormat();

    private Money() {
    }

    public static BigDecimal parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Сумма не указана");
        }
        String normalized = raw.trim().replace(',', '.').replace(" ", "");
        final BigDecimal amount;
        try {
            amount = new BigDecimal(normalized);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Некорректная сумма: " + raw + ". Ожидается число, например 1500.50");
        }
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Сумма должна быть положительной: " + raw);
        }
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);
        if (rounded.signum() <= 0) {
            throw new IllegalArgumentException("Сумма слишком мала: " + raw + ". Минимум 0.01");
        }
        return rounded;
    }

    public static String format(BigDecimal value) {
        return FORMAT.format(value == null ? BigDecimal.ZERO : value);
    }

    public static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }

    private static DecimalFormat createFormat() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');
        DecimalFormat format = new DecimalFormat("#,##0.00", symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format;
    }
}
