package com.promoit.cashflow.cli;

import com.promoit.cashflow.core.NotificationService;

/** Вывод уведомлений сервисов в терминал. */
public final class ConsoleNotificationService implements NotificationService {

    private final ConsoleIO console;

    public ConsoleNotificationService(ConsoleIO console) {
        this.console = console;
    }

    @Override
    public void info(String message) {
        console.print("[i] " + message);
    }

    @Override
    public void warn(String message) {
        console.print("[!] " + message);
    }
}
