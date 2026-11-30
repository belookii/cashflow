package com.promoit.cashflow.core;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

/** Разбор даты пользовательского ввода. */
public final class InputParser {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern DATE_LIKE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private InputParser() {
    }

    public static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(raw.trim(), DATE_FORMAT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Некорректная дата: " + raw + ". Ожидается формат ГГГГ-ММ-ДД");
        }
    }

    public static boolean isDateToken(String raw) {
        return raw != null && DATE_LIKE.matcher(raw.trim()).matches();
    }
}
