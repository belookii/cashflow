package com.promoit.cashflow.cli;

import com.promoit.cashflow.core.AuthService;
import com.promoit.cashflow.core.FinanceService;
import com.promoit.cashflow.core.NotificationService;
import com.promoit.cashflow.core.PasswordHasher;
import com.promoit.cashflow.core.ReportService;
import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.core.UserStore;
import com.promoit.cashflow.core.WalletStore;
import com.promoit.cashflow.core.impl.AuthServiceImpl;
import com.promoit.cashflow.core.impl.FinanceServiceImpl;
import com.promoit.cashflow.core.impl.ReportServiceImpl;
import com.promoit.cashflow.infra.CsvWalletCodec;
import com.promoit.cashflow.infra.JsonMapper;
import com.promoit.cashflow.infra.JsonUserStore;
import com.promoit.cashflow.infra.JsonWalletCodec;
import com.promoit.cashflow.infra.JsonWalletStore;
import com.promoit.cashflow.infra.WalletCodec;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Точка сборки приложения и цикл чтения команд. */
public final class CliApplication {

    private final ConsoleIO console;
    private final CommandDispatcher dispatcher;
    private final UserStore userStore;
    private final WalletStore walletStore;

    public CliApplication(ConsoleIO console, CommandDispatcher dispatcher,
                          UserStore userStore, WalletStore walletStore) {
        this.console = console;
        this.dispatcher = dispatcher;
        this.userStore = userStore;
        this.walletStore = walletStore;
    }

    public static CliApplication create(ConsoleIO console, Path dataDirectory) {
        Session session = new Session();
        NotificationService notifications = new ConsoleNotificationService(console);
        UserStore userStore = new JsonUserStore(dataDirectory.resolve("users.json"), JsonMapper.get());
        WalletStore walletStore = new JsonWalletStore(dataDirectory.resolve("wallets"), JsonMapper.get());
        AuthService auth = new AuthServiceImpl(userStore, walletStore, session, new PasswordHasher(), notifications);
        FinanceService finance = new FinanceServiceImpl(session, walletStore, notifications);
        ReportService reports = new ReportServiceImpl(session, notifications);
        Map<String, WalletCodec> codecs = new LinkedHashMap<>();
        WalletCodec csvCodec = new CsvWalletCodec();
        WalletCodec jsonCodec = new JsonWalletCodec(JsonMapper.get());
        codecs.put(csvCodec.format(), csvCodec);
        codecs.put(jsonCodec.format(), jsonCodec);
        CommandDispatcher dispatcher = new CommandDispatcher(auth, finance, reports, session, userStore,
                walletStore, codecs, console);
        return new CliApplication(console, dispatcher, userStore, walletStore);
    }

    public void run() {
        console.print("CashFlow — управление личными финансами. Введите help для списка команд.");
        boolean running = true;
        while (running) {
            String line = console.readLine();
            if (line == null) {
                break;
            }
            try {
                running = dispatcher.execute(line);
            } catch (RuntimeException exception) {
                console.printError(exception.getMessage() == null ? exception.toString() : exception.getMessage());
            }
        }
        walletStore.flush();
        userStore.flush();
    }
}
