package com.promoit.cashflow.infra;

import com.promoit.cashflow.infra.dto.TransactionData;
import com.promoit.cashflow.model.Budget;
import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.Transaction;
import com.promoit.cashflow.model.Wallet;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Экспорт и импорт снимка кошелька в формате CSV (разделитель — ';'). */
public final class CsvWalletCodec implements WalletCodec {

    private static final String HEADER = "# cashflow-wallet-v1";

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public void export(Wallet wallet, Path path) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (String category : wallet.categories(CategoryType.INCOME)) {
            lines.add(row("CATEGORY", "INCOME", category));
        }
        for (String category : wallet.categories(CategoryType.EXPENSE)) {
            lines.add(row("CATEGORY", "EXPENSE", category));
        }
        for (Budget budget : wallet.budgets().values()) {
            lines.add(row("BUDGET", budget.category(), budget.limit().toPlainString()));
        }
        for (Transaction transaction : wallet.transactions()) {
            lines.add(row("TRANSACTION", transaction.id().toString(), transaction.type().name(),
                    transaction.category(), transaction.amount().toPlainString(), transaction.date().toString(),
                    transaction.description()));
        }
        Path parent = path.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    @Override
    public void importInto(Wallet wallet, Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !lines.get(0).trim().equals(HEADER)) {
            throw new IllegalArgumentException("Некорректный CSV-файл: отсутствует заголовок " + HEADER);
        }
        Set<String> income = new LinkedHashSet<>();
        Set<String> expense = new LinkedHashSet<>();
        Map<String, Budget> budgets = new LinkedHashMap<>();
        List<Transaction> transactions = new ArrayList<>();
        for (int index = 1; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line.isBlank() || line.trim().startsWith("#")) {
                continue;
            }
            List<String> fields = parseLine(line);
            if (fields.isEmpty()) {
                continue;
            }
            applyRow(fields, index + 1, income, expense, budgets, transactions);
        }
        for (String category : budgets.keySet()) {
            if (!expense.contains(category)) {
                throw new IllegalArgumentException("Бюджет ссылается на неизвестную категорию расхода: " + category);
            }
        }
        wallet.replaceData(income, expense, budgets, transactions);
    }

    private void applyRow(List<String> fields, int lineNumber, Set<String> income, Set<String> expense,
                          Map<String, Budget> budgets, List<Transaction> transactions) {
        switch (fields.get(0)) {
            case "CATEGORY" -> {
                requireSize(fields, 3, lineNumber);
                Set<String> target = CategoryType.fromString(fields.get(1)) == CategoryType.INCOME
                        ? income : expense;
                target.add(fields.get(2));
            }
            case "BUDGET" -> {
                requireSize(fields, 3, lineNumber);
                budgets.put(fields.get(1), new Budget(fields.get(1), Money.parse(fields.get(2))));
            }
            case "TRANSACTION" -> {
                requireSize(fields, 7, lineNumber);
                TransactionData data = new TransactionData(fields.get(1), fields.get(2), fields.get(3),
                        fields.get(4), fields.get(5), fields.get(6));
                transactions.add(WalletSerializer.toTransaction(data));
            }
            default -> throw new IllegalArgumentException("Неизвестная запись CSV в строке " + lineNumber
                    + ": " + fields.get(0));
        }
    }

    private void requireSize(List<String> fields, int expected, int lineNumber) {
        if (fields.size() != expected) {
            throw new IllegalArgumentException("Некорректное число полей в строке " + lineNumber
                    + ": ожидалось " + expected + ", получено " + fields.size());
        }
    }

    private String row(String... fields) {
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < fields.length; index++) {
            if (index > 0) {
                builder.append(';');
            }
            builder.append(escape(fields[index] == null ? "" : fields[index]));
        }
        return builder.toString();
    }

    private String escape(String field) {
        if (field.contains(";") || field.contains("\"") || field.contains("\n") || field.contains("\r")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }

    private List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '"') {
                if (quoted && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    current.append('"');
                    index++;
                } else {
                    quoted = !quoted;
                }
            } else if (character == ';' && !quoted) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Незакрытая кавычка в CSV-строке: " + line);
        }
        fields.add(current.toString());
        return fields;
    }
}
