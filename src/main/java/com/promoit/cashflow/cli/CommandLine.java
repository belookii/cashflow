package com.promoit.cashflow.cli;

import java.util.ArrayList;
import java.util.List;

/** Разбор строки команды с поддержкой кавычек для аргументов с пробелами. */
public final class CommandLine {

    private CommandLine() {
    }

    public static List<String> parse(String line) {
        List<String> arguments = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char quote = 0;
        boolean hasToken = false;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (quote != 0) {
                if (character == quote) {
                    quote = 0;
                } else {
                    current.append(character);
                }
                continue;
            }
            if (character == '"' || character == '\'') {
                quote = character;
                hasToken = true;
            } else if (Character.isWhitespace(character)) {
                if (hasToken) {
                    arguments.add(current.toString());
                    current.setLength(0);
                    hasToken = false;
                }
            } else {
                current.append(character);
                hasToken = true;
            }
        }
        if (quote != 0) {
            throw new IllegalArgumentException("Незакрытая кавычка в команде");
        }
        if (hasToken) {
            arguments.add(current.toString());
        }
        return arguments;
    }

    public static String join(List<String> arguments, int from) {
        return String.join(" ", arguments.subList(from, arguments.size()));
    }

    public static String join(List<String> arguments, int from, int to) {
        return String.join(" ", arguments.subList(from, to));
    }

    public static String require(List<String> arguments, int index, String description) {
        if (index >= arguments.size()) {
            throw new IllegalArgumentException("Не указано: " + description);
        }
        return arguments.get(index);
    }
}
