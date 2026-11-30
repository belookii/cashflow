package com.promoit.cashflow.cli;

import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Реализация терминала на стандартных потоках ввода/вывода. */
public final class SystemConsoleIO implements ConsoleIO {

    private final BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    private final PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true,
            StandardCharsets.UTF_8);
    private final PrintStream err = new PrintStream(new FileOutputStream(FileDescriptor.err), true,
            StandardCharsets.UTF_8);

    @Override
    public String readLine() {
        try {
            return reader.readLine();
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать команду", exception);
        }
    }

    @Override
    public void print(String message) {
        out.println(message);
    }

    @Override
    public void printError(String message) {
        err.println("[ошибка] " + message);
    }
}
