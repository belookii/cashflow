package com.promoit.cashflow.infra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.promoit.cashflow.core.PasswordHasher;
import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.core.impl.AuthServiceImpl;
import com.promoit.cashflow.core.impl.FinanceServiceImpl;
import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.Transaction;
import com.promoit.cashflow.model.TransactionType;
import com.promoit.cashflow.model.Wallet;
import com.promoit.cashflow.support.RecordingNotifications;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersistenceIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void walletIsLoadedAgainAfterLogin() throws IOException {
        Path data = tempDir.resolve("data");
        createAndFillWallet(data);

        Session restoredSession = new Session();
        JsonUserStore restoredUsers = new JsonUserStore(data.resolve("users.json"), JsonMapper.get());
        JsonWalletStore restoredWallets = new JsonWalletStore(data.resolve("wallets"), JsonMapper.get());
        RecordingNotifications notifications = new RecordingNotifications();
        AuthServiceImpl restoredAuth = new AuthServiceImpl(restoredUsers, restoredWallets, restoredSession,
                new PasswordHasher(), notifications);

        restoredAuth.login("alice", "secret123");
        Wallet wallet = restoredSession.wallet();
        assertEquals(Money.parse("20000"), wallet.totalIncome());
        assertEquals(Money.parse("300"), wallet.totalExpense());
        assertEquals(Money.parse("4000"), wallet.budgets().get("Еда").limit());
        assertTrue(wallet.hasCategory(CategoryType.EXPENSE, "Такси"));
    }

    @Test
    void passwordIsNotStoredInPlainText() throws IOException {
        Path data = tempDir.resolve("data");
        createAndFillWallet(data);

        String content = Files.readString(data.resolve("users.json"), StandardCharsets.UTF_8);
        assertFalse(content.contains("secret123"));
        assertTrue(content.contains("passwordHash"));
    }

    @Test
    void jsonExportImportRoundTripPreservesWalletState() throws IOException {
        Path data = tempDir.resolve("data");
        createAndFillWallet(data);
        Wallet source = new JsonWalletStore(data.resolve("wallets"), JsonMapper.get()).load("alice");
        Path file = tempDir.resolve("snapshot.json");

        WalletCodec codec = new JsonWalletCodec(JsonMapper.get());
        codec.export(source, file);
        Wallet target = new Wallet("alice");
        codec.importInto(target, file);

        assertEquals(source.transactions().size(), target.transactions().size());
        assertEquals(source.totalIncome(), target.totalIncome());
        assertEquals(source.budgets().get("Еда").limit(), target.budgets().get("Еда").limit());
        assertEquals(source.categories(CategoryType.EXPENSE), target.categories(CategoryType.EXPENSE));
    }

    @Test
    void csvExportImportRoundTripPreservesEscapedValues() throws IOException {
        Wallet source = new Wallet("alice");
        source.addCategory(CategoryType.EXPENSE, "Кофе; выпечка");
        source.setBudget("Кофе; выпечка", Money.parse("1000"));
        source.addTransaction(new Transaction(TransactionType.EXPENSE, "Кофе; выпечка",
                Money.parse("300"), LocalDate.of(2026, 11, 30), "капучино; \"двойной\""));
        Path file = tempDir.resolve("snapshot.csv");

        WalletCodec codec = new CsvWalletCodec();
        codec.export(source, file);
        Wallet target = new Wallet("alice");
        codec.importInto(target, file);

        assertEquals(1, target.transactions().size());
        assertEquals("капучино; \"двойной\"", target.transactions().get(0).description());
        assertTrue(target.hasCategory(CategoryType.EXPENSE, "Кофе; выпечка"));
        assertEquals(Money.parse("1000"), target.budgets().get("Кофе; выпечка").limit());
    }

    @Test
    void invalidCsvImportIsRejectedWithoutChangingWallet() throws IOException {
        Path file = tempDir.resolve("bad.csv");
        Files.writeString(file, "# cashflow-wallet-v1\nUNKNOWN;value\n", StandardCharsets.UTF_8);
        Wallet wallet = new Wallet("alice");

        assertThrows(IllegalArgumentException.class, () -> new CsvWalletCodec().importInto(wallet, file));
        assertTrue(wallet.transactions().isEmpty());
    }

    private void createAndFillWallet(Path data) {
        JsonUserStore users = new JsonUserStore(data.resolve("users.json"), JsonMapper.get());
        JsonWalletStore wallets = new JsonWalletStore(data.resolve("wallets"), JsonMapper.get());
        Session session = new Session();
        RecordingNotifications notifications = new RecordingNotifications();
        AuthServiceImpl auth = new AuthServiceImpl(users, wallets, session,
                new PasswordHasher(), notifications);
        FinanceServiceImpl finance = new FinanceServiceImpl(session, wallets, notifications);

        auth.register("alice", "secret123");
        auth.login("alice", "secret123");
        finance.addIncome("Зарплата", "20000", "2026-11-01", "");
        finance.addExpense("Еда", "300", "2026-11-02", "");
        finance.setBudget("Еда", "4000");
        wallets.flush();
        users.flush();
    }
}
