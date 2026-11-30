package com.promoit.cashflow.cli;

import com.promoit.cashflow.model.BudgetStatus;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.Summary;
import com.promoit.cashflow.model.Wallet;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Форматирование сводок и таблиц для терминала и файла. */
public final class ReportFormatter {

    private ReportFormatter() {
    }

    public static String summary(Summary summary, String header) {
        List<String> lines = new ArrayList<>();
        lines.add(header);
        lines.add("Общий доход: " + Money.format(summary.income()));
        lines.add("Общие расходы: " + Money.format(summary.expense()));
        lines.add("Баланс: " + Money.format(summary.balance()));
        lines.add("");
        lines.add("Доходы по категориям:");
        lines.add(categoryTable(summary.incomeByCategory()));
        lines.add("");
        lines.add("Расходы по категориям:");
        lines.add(categoryTable(summary.expenseByCategory()));
        return String.join(System.lineSeparator(), lines);
    }

    public static String budgets(List<BudgetStatus> statuses) {
        List<List<String>> rows = new ArrayList<>();
        for (BudgetStatus status : statuses) {
            rows.add(List.of(status.category(), Money.format(status.limit()), Money.format(status.spent()),
                    Money.format(status.remaining())));
        }
        StringBuilder result = new StringBuilder("Бюджет по категориям:");
        result.append(System.lineSeparator());
        result.append(table(List.of("Категория", "Лимит", "Потрачено", "Оставшийся бюджет"), rows));
        return result.toString();
    }

    public static String status(String login, Wallet wallet) {
        return String.join(System.lineSeparator(),
                "Пользователь: " + login,
                "Общий доход: " + Money.format(wallet.totalIncome()),
                "Общие расходы: " + Money.format(wallet.totalExpense()),
                "Текущий баланс: " + Money.format(wallet.balance()),
                "Операций: " + wallet.transactions().size(),
                "Бюджетов: " + wallet.budgets().size());
    }

    public static String table(List<String> headers, List<List<String>> rows) {
        if (rows.isEmpty()) {
            return "<пусто>";
        }
        int[] widths = new int[headers.size()];
        for (int column = 0; column < headers.size(); column++) {
            widths[column] = headers.get(column).length();
        }
        for (List<String> row : rows) {
            for (int column = 0; column < Math.min(row.size(), widths.length); column++) {
                widths[column] = Math.max(widths[column], row.get(column).length());
            }
        }
        StringBuilder result = new StringBuilder();
        result.append(border(widths)).append(System.lineSeparator());
        result.append(line(headers, widths)).append(System.lineSeparator());
        result.append(border(widths));
        for (List<String> row : rows) {
            result.append(System.lineSeparator()).append(line(row, widths));
        }
        result.append(System.lineSeparator()).append(border(widths));
        return result.toString();
    }

    private static String categoryTable(Map<String, BigDecimal> values) {
        List<List<String>> rows = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : values.entrySet()) {
            rows.add(List.of(entry.getKey(), Money.format(entry.getValue())));
        }
        return table(List.of("Категория", "Сумма"), rows);
    }

    private static String border(int[] widths) {
        StringBuilder result = new StringBuilder("+");
        for (int width : widths) {
            result.append("-".repeat(width + 2)).append('+');
        }
        return result.toString();
    }

    private static String line(List<String> values, int[] widths) {
        StringBuilder result = new StringBuilder("|");
        for (int column = 0; column < widths.length; column++) {
            String value = column < values.size() ? values.get(column) : "";
            result.append(' ').append(value);
            result.append(" ".repeat(widths[column] - value.length() + 1)).append('|');
        }
        return result.toString();
    }
}
