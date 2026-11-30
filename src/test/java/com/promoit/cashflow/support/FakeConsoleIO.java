package com.promoit.cashflow.support;

import com.promoit.cashflow.cli.ConsoleIO;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/** Консоль для тестирования сценариев команд. */
public final class FakeConsoleIO implements ConsoleIO {

    private final Queue<String> inputs = new ArrayDeque<>();
    private final List<String> output = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    public FakeConsoleIO(String... lines) {
        inputs.addAll(List.of(lines));
    }

    @Override
    public String readLine() {
        return inputs.poll();
    }

    @Override
    public void print(String message) {
        output.add(message);
    }

    @Override
    public void printError(String message) {
        errors.add(message);
    }

    public List<String> output() {
        return List.copyOf(output);
    }

    public List<String> errors() {
        return List.copyOf(errors);
    }

    public String allOutput() {
        return String.join("\n", output);
    }

    public String allErrors() {
        return String.join("\n", errors);
    }
}
