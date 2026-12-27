package com.promoit.cashflow;

import com.promoit.cashflow.cli.CliApplication;
import com.promoit.cashflow.cli.SystemConsoleIO;
import java.nio.file.Path;

/** Точка входа консольного приложения. */
public final class CashFlowApp {

    private static final String VERSION_FLAG = "--version";

    private CashFlowApp() {
    }

    public static void main(String[] args) {
        if (args.length > 0 && VERSION_FLAG.equals(args[0])) {
            System.out.println("cashflow " + version());
            return;
        }
        Path dataDirectory = args.length > 0 ? Path.of(args[0]) : Path.of("data");
        CliApplication.create(new SystemConsoleIO(), dataDirectory).run();
    }

    private static String version() {
        Package appPackage = CashFlowApp.class.getPackage();
        String implementationVersion = appPackage == null ? null : appPackage.getImplementationVersion();
        return implementationVersion == null ? "dev" : implementationVersion;
    }
}
