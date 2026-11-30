package com.promoit.cashflow.cli;

/** Абстракция терминала для тестирования CLI. */
public interface ConsoleIO {

    String readLine();

    void print(String message);

    void printError(String message);
}
