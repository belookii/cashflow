package com.promoit.cashflow.cli;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.promoit.cashflow.support.FakeConsoleIO;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliApplicationTest {

    @TempDir
    Path tempDir;

    @Test
    void fullUserScenarioWorksAndSavesData() throws IOException {
        Path data = tempDir.resolve("data");
        FakeConsoleIO console = new FakeConsoleIO(
                "register alice secret123",
                "login alice secret123",
                "income Зарплата 63000 2026-11-01",
                "expense Еда 300 2026-11-02",
                "expense Развлечения 3000",
                "budget set Еда 4000",
                "report",
                "exit");

        CliApplication.create(console, data).run();

        String output = console.allOutput();
        assertTrue(output.contains("Общий доход: 63,000.00"));
        assertTrue(output.contains("Общие расходы: 3,300.00"));
        assertTrue(output.contains("Оставшийся бюджет"));
        assertTrue(console.errors().isEmpty());
        assertTrue(Files.exists(data.resolve("users.json")));
        assertTrue(Files.exists(data.resolve("wallets").resolve("alice.json")));
    }

    @Test
    void helpListsSupportedCommands() {
        FakeConsoleIO console = new FakeConsoleIO("help", "exit");

        CliApplication.create(console, tempDir.resolve("data")).run();

        String output = console.allOutput();
        assertTrue(output.contains("register <логин> <пароль>"));
        assertTrue(output.contains("report [опции]"));
        assertTrue(output.contains("export <csv|json> <файл>"));
    }

    @Test
    void requiresLoginForFinancialCommands() {
        FakeConsoleIO console = new FakeConsoleIO("report", "expense Еда 100", "exit");

        CliApplication.create(console, tempDir.resolve("data")).run();

        assertTrue(console.allErrors().contains("Сначала выполните вход"));
    }

    @Test
    void reportCanBeSavedToFile() throws IOException {
        Path data = tempDir.resolve("data");
        Path report = tempDir.resolve("report.txt");
        FakeConsoleIO console = new FakeConsoleIO(
                "register alice secret123",
                "login alice secret123",
                "income Зарплата 1000",
                "report --file \"" + report + "\"",
                "exit");

        CliApplication.create(console, data).run();

        String content = Files.readString(report, StandardCharsets.UTF_8);
        assertTrue(content.contains("Общий доход: 1,000.00"));
        assertTrue(console.allOutput().contains("Отчёт сохранён в файл"));
    }

    @Test
    void exportAndImportCommandsWork() {
        Path data = tempDir.resolve("data");
        Path snapshot = tempDir.resolve("snapshot.csv");
        FakeConsoleIO console = new FakeConsoleIO(
                "register alice secret123",
                "login alice secret123",
                "expense Еда 300",
                "export csv \"" + snapshot + "\"",
                "import csv \"" + snapshot + "\"",
                "exit");

        CliApplication.create(console, data).run();

        assertTrue(console.allOutput().contains("Данные экспортированы в CSV"));
        assertTrue(console.allOutput().contains("Данные импортированы из CSV"));
        assertTrue(console.errors().isEmpty());
    }

    @Test
    void categoryNameWithSpacesCanBeUsedWithoutQuotes() {
        FakeConsoleIO console = new FakeConsoleIO(
                "register alice secret123",
                "login alice secret123",
                "expense Коммунальные услуги 3000",
                "report",
                "exit");

        CliApplication.create(console, tempDir.resolve("data")).run();

        assertTrue(console.allOutput().contains("Расход добавлен: Коммунальные услуги — 3,000.00"));
        assertTrue(console.allOutput().contains("| Коммунальные услуги | 3,000.00"));
        assertTrue(console.errors().isEmpty());
    }

    @Test
    void invalidDateIsRejectedInsteadOfBeingTreatedAsDescription() {
        FakeConsoleIO console = new FakeConsoleIO(
                "register alice secret123",
                "login alice secret123",
                "expense Еда 300 2026-13-01",
                "exit");

        CliApplication.create(console, tempDir.resolve("data")).run();

        assertTrue(console.allErrors().contains("Некорректная дата: 2026-13-01"));
        assertFalse(console.allOutput().contains("Расход добавлен"));
    }

    @Test
    void unknownCommandProducesClearError() {
        FakeConsoleIO console = new FakeConsoleIO("unknown", "exit");

        CliApplication.create(console, tempDir.resolve("data")).run();

        assertTrue(console.allErrors().contains("Неизвестная команда: unknown"));
    }
}
