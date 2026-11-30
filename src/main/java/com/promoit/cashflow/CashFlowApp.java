package com.promoit.cashflow;

import com.promoit.cashflow.cli.CliApplication;
import com.promoit.cashflow.cli.SystemConsoleIO;
import java.nio.file.Path;

/** Главный класс терминального приложения. */
public final class CashFlowApp {

    private CashFlowApp() {
    }

    public static void main(String[] args) {
        Path dataDirectory = args.length > 0 ? Path.of(args[0]) : Path.of("data");
        CliApplication.create(new SystemConsoleIO(), dataDirectory).run();
    }
}
