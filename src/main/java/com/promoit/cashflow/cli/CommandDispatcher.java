package com.promoit.cashflow.cli;

import com.promoit.cashflow.core.AuthService;
import com.promoit.cashflow.core.FinanceService;
import com.promoit.cashflow.core.InputParser;
import com.promoit.cashflow.core.ReportService;
import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.core.UserStore;
import com.promoit.cashflow.core.WalletStore;
import com.promoit.cashflow.infra.WalletCodec;
import com.promoit.cashflow.model.BudgetStatus;
import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.ReportFilter;
import com.promoit.cashflow.model.Summary;
import com.promoit.cashflow.model.TransactionType;
import com.promoit.cashflow.model.Wallet;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Исполнение команд пользователя в консоли. */
public final class CommandDispatcher {

    private static final String HELP = String.join("\n",
            "Команды приложения:",
            "  help                                  — показать эту справку",
            "  register <логин> <пароль>              — зарегистрировать пользователя",
            "  login <логин> <пароль>                 — войти в систему",
            "  logout                                — выйти из учётной записи",
            "  status                                — баланс и сводка текущего пользователя",
            "  income <категория> <сумма> [дата] [описание] — добавить доход",
            "  expense <категория> <сумма> [дата] [описание] — добавить расход",
            "  category add <income|expense> <имя>   — создать категорию",
            "  category rename <income|expense> <старое> <новое> — переименовать категорию",
            "  category delete <income|expense> <имя> — удалить категорию",
            "  budget set <категория> <лимит>        — установить бюджет расхода",
            "  budget edit <категория> <лимит>       — изменить бюджет",
            "  budget remove <категория>             — удалить бюджет",
            "  budget list                           — показать бюджеты и остатки",
            "  report [опции]                        — сводка доходов/расходов и бюджетов",
            "  export <csv|json> <файл>              — сохранить снимок кошелька",
            "  import <csv|json> <файл>              — загрузить снимок кошелька",
            "  exit                                  — сохранить данные и выйти",
            "Опции report: --from ГГГГ-ММ-ДД --to ГГГГ-ММ-ДД --type income|expense",
            "              --categories Еда,Такси --file отчёт.txt",
            "Примеры: report period 2026-01-01 2026-12-31",
            "         report category expense Еда,Такси --file report.txt",
            " Дата по умолчанию — сегодня. Имена с пробелами заключайте в кавычки.");

    private final AuthService auth;
    private final FinanceService finance;
    private final ReportService reports;
    private final Session session;
    private final UserStore userStore;
    private final WalletStore walletStore;
    private final Map<String, WalletCodec> codecs;
    private final ConsoleIO console;

    public CommandDispatcher(AuthService auth, FinanceService finance, ReportService reports, Session session,
                             UserStore userStore, WalletStore walletStore,
                             Map<String, WalletCodec> codecs, ConsoleIO console) {
        this.auth = auth;
        this.finance = finance;
        this.reports = reports;
        this.session = session;
        this.userStore = userStore;
        this.walletStore = walletStore;
        this.codecs = codecs;
        this.console = console;
    }

    /** @return false, если пользователь запросил выход. */
    public boolean execute(String input) {
        if (input == null || input.isBlank()) {
            return true;
        }
        List<String> args = CommandLine.parse(input.trim());
        String command = args.get(0).toLowerCase(Locale.ROOT);
        switch (command) {
            case "help" -> console.print(HELP);
            case "register" -> {
                requireArgs(args, 3, "register <логин> <пароль>");
                auth.register(args.get(1), args.get(2));
            }
            case "login" -> {
                requireArgs(args, 3, "login <логин> <пароль>");
                auth.login(args.get(1), args.get(2));
            }
            case "logout" -> auth.logout();
            case "status", "whoami" -> console.print(
                    ReportFormatter.status(auth.currentLogin(), finance.currentWallet()));
            case "income" -> addTransaction(args, true);
            case "expense" -> addTransaction(args, false);
            case "category" -> handleCategory(args);
            case "budget" -> handleBudget(args);
            case "report" -> handleReport(args);
            case "export" -> transfer(args, false);
            case "import" -> transfer(args, true);
            case "exit", "quit" -> {
                walletStore.flush();
                userStore.flush();
                console.print("Данные сохранены. До свидания!");
                return false;
            }
            default -> console.printError("Неизвестная команда: " + command + ". Введите help для справки.");
        }
        return true;
    }

    private void addTransaction(List<String> args, boolean income) {
        requireAuth();
        requireArgs(args, 3, (income ? "income" : "expense") + " <категория> <сумма> [дата] [описание]");
        int amountIndex = findAmountIndex(args);
        if (amountIndex < 2) {
            throw new IllegalArgumentException("Не указана или некорректна сумма операции. Формат: "
                    + (income ? "income" : "expense") + " <категория> <сумма> [дата] [описание]");
        }
        String category = CommandLine.join(args, 1, amountIndex);
        String amount = args.get(amountIndex);
        String date = null;
        int descriptionFrom = amountIndex + 1;
        if (args.size() > descriptionFrom && InputParser.isDateToken(args.get(descriptionFrom))) {
            date = args.get(descriptionFrom);
            InputParser.parseDate(date);
            descriptionFrom++;
        }
        String description = args.size() > descriptionFrom ? CommandLine.join(args, descriptionFrom) : "";
        if (income) {
            finance.addIncome(category, amount, date, description);
        } else {
            finance.addExpense(category, amount, date, description);
        }
    }

    private int findAmountIndex(List<String> args) {
        for (int index = 1; index < args.size(); index++) {
            try {
                new BigDecimal(args.get(index).trim().replace(',', '.'));
                return index;
            } catch (NumberFormatException exception) {
                // это ещё не сумма, продолжаем искать
            }
        }
        return -1;
    }

    private void handleCategory(List<String> args) {
        requireAuth();
        requireArgs(args, 2, "category <add|rename|delete> ...");
        String action = args.get(1).toLowerCase(Locale.ROOT);
        switch (action) {
            case "add" -> {
                requireArgs(args, 4, "category add <income|expense> <имя>");
                finance.addCategory(CategoryType.fromString(args.get(2)), CommandLine.join(args, 3));
            }
            case "rename" -> {
                requireArgs(args, 5, "category rename <income|expense> <старое> <новое>");
                finance.renameCategory(CategoryType.fromString(args.get(2)), args.get(3), CommandLine.join(args, 4));
            }
            case "delete" -> {
                requireArgs(args, 4, "category delete <income|expense> <имя>");
                finance.deleteCategory(CategoryType.fromString(args.get(2)), CommandLine.join(args, 3));
            }
            default -> console.printError("Неизвестное действие с категорией: " + action);
        }
    }

    private void handleBudget(List<String> args) {
        requireAuth();
        requireArgs(args, 2, "budget <set|edit|remove|list> ...");
        String action = args.get(1).toLowerCase(Locale.ROOT);
        switch (action) {
            case "set", "edit" -> {
                requireArgs(args, 4, "budget " + action + " <категория> <лимит>");
                String category = CommandLine.join(args, 2, args.size() - 1);
                String limit = args.get(args.size() - 1);
                if (action.equals("set")) {
                    finance.setBudget(category, limit);
                } else {
                    finance.updateBudget(category, limit);
                }
            }
            case "remove" -> {
                requireArgs(args, 3, "budget remove <категория>");
                finance.removeBudget(CommandLine.join(args, 2));
            }
            case "list", "report" -> console.print(ReportFormatter.budgets(reports.budgetStatuses()));
            default -> console.printError("Неизвестное действие с бюджетом: " + action);
        }
    }

    private void handleReport(List<String> args) {
        requireAuth();
        LocalDate from = null;
        LocalDate to = null;
        Set<TransactionType> types = Set.of();
        Set<String> categories = Set.of();
        String file = null;
        int index = 1;
        if (args.size() > 1) {
            String shortcut = args.get(1).toLowerCase(Locale.ROOT);
            if (shortcut.equals("period")) {
                requireArgs(args, 4, "report period <с> <по>");
                from = InputParser.parseDate(args.get(2));
                to = InputParser.parseDate(args.get(3));
                index = 4;
            } else if (shortcut.equals("category")) {
                requireArgs(args, 3, "report category <income|expense> <категории через запятую>");
                types = Set.of(TransactionType.fromString(args.get(2)));
                List<String> categoryTokens = new ArrayList<>();
                index = 3;
                while (index < args.size() && !args.get(index).startsWith("--")) {
                    categoryTokens.add(args.get(index++));
                }
                categories = splitCategories(String.join(",", categoryTokens));
            } else if (shortcut.equals("all")) {
                index = 2;
            }
        }
        while (index < args.size()) {
            String option = args.get(index++);
            switch (option) {
                case "--from" -> from = InputParser.parseDate(CommandLine.require(args, index++, "--from ГГГГ-ММ-ДД"));
                case "--to" -> to = InputParser.parseDate(CommandLine.require(args, index++, "--to ГГГГ-ММ-ДД"));
                case "--type" -> types = Set.of(TransactionType.fromString(
                        CommandLine.require(args, index++, "--type income|expense")));
                case "--categories" -> categories = splitCategories(
                        CommandLine.require(args, index++, "--categories имя1,имя2"));
                case "--file" -> {
                    file = CommandLine.require(args, index, "--file <путь>");
                    index = args.size();
                }
                default -> throw new IllegalArgumentException("Неизвестная опция report: " + option);
            }
        }
        Summary summary = reports.summary(new ReportFilter(from, to, types, categories));
        List<BudgetStatus> statuses = reports.budgetStatuses();
        String header = "Отчёт " + describeFilter(from, to, types, categories);
        String text = ReportFormatter.summary(summary, header) + System.lineSeparator()
                + ReportFormatter.budgets(statuses);
        if (file == null) {
            console.print(text);
        } else {
            writeReport(Path.of(file), text);
            console.print("Отчёт сохранён в файл: " + file);
        }
    }

    private void transfer(List<String> args, boolean importData) {
        requireAuth();
        requireArgs(args, 3, (importData ? "import" : "export") + " <csv|json> <файл>");
        WalletCodec codec = codecs.get(args.get(1).toLowerCase(Locale.ROOT));
        if (codec == null) {
            throw new IllegalArgumentException("Неизвестный формат: " + args.get(1) + ". Доступно: csv, json");
        }
        Path path = Path.of(CommandLine.join(args, 2));
        try {
            Wallet wallet = finance.currentWallet();
            if (importData) {
                codec.importInto(wallet, path);
                walletStore.save(session.requireLogin(), wallet);
                console.print("Данные импортированы из " + codec.format().toUpperCase(Locale.ROOT) + ": " + path);
            } else {
                codec.export(wallet, path);
                console.print("Данные экспортированы в " + codec.format().toUpperCase(Locale.ROOT) + ": " + path);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Ошибка работы с файлом " + path + ": "
                    + exception.getMessage(), exception);
        }
    }

    private void requireAuth() {
        finance.currentWallet();
    }

    private void requireArgs(List<String> args, int minimum, String usage) {
        if (args.size() < minimum) {
            throw new IllegalArgumentException("Недостаточно аргументов. Формат: " + usage);
        }
    }

    private Set<String> splitCategories(String raw) {
        Set<String> result = new LinkedHashSet<>();
        for (String category : Arrays.asList(raw.split(",", -1))) {
            if (!category.isBlank()) {
                result.add(category.trim());
            }
        }
        return result;
    }

    private String describeFilter(LocalDate from, LocalDate to, Set<TransactionType> types, Set<String> categories) {
        StringBuilder result = new StringBuilder();
        if (from != null || to != null) {
            result.append("за период ").append(from == null ? "..." : from)
                    .append(" — ").append(to == null ? "..." : to);
        } else {
            result.append("за всё время");
        }
        if (!types.isEmpty()) {
            result.append(", тип: ");
            types.forEach(type -> result.append(type.displayName()));
        }
        if (!categories.isEmpty()) {
            result.append(", категории: ").append(String.join(", ", categories));
        }
        return result.toString();
    }

    private void writeReport(Path path, String text) {
        try {
            Path parent = path.toAbsolutePath().getParent();
            Files.createDirectories(parent);
            Files.writeString(path, text, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сохранить отчёт в файл " + path, exception);
        }
    }
}
