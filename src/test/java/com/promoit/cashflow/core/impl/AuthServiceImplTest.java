package com.promoit.cashflow.core.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.promoit.cashflow.core.PasswordHasher;
import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.model.Money;
import com.promoit.cashflow.model.Transaction;
import com.promoit.cashflow.model.TransactionType;
import com.promoit.cashflow.support.InMemoryUserStore;
import com.promoit.cashflow.support.InMemoryWalletStore;
import com.promoit.cashflow.support.RecordingNotifications;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceImplTest {

    private InMemoryUserStore users;
    private InMemoryWalletStore wallets;
    private Session session;
    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserStore();
        wallets = new InMemoryWalletStore();
        session = new Session();
        service = new AuthServiceImpl(users, wallets, session, new PasswordHasher(), new RecordingNotifications());
    }

    @Test
    void registersAndLogsInUser() {
        service.register("alice", "secret123");

        assertFalse(service.isLoggedIn());
        service.login("alice", "secret123");
        assertTrue(service.isLoggedIn());
        assertEquals("alice", service.currentLogin());
        assertEquals("alice", session.wallet().ownerLogin());
    }

    @Test
    void supportsSeveralUsersWithSeparateWallets() {
        service.register("alice", "secret123");
        service.register("bob", "secret456");

        service.login("alice", "secret123");
        session.wallet().addTransaction(new Transaction(TransactionType.INCOME, "Зарплата",
                Money.parse("1000"), LocalDate.now(), ""));
        service.logout();
        service.login("bob", "secret456");

        assertEquals("bob", service.currentLogin());
        assertEquals(0, session.wallet().transactions().size());
    }

    @Test
    void rejectsDuplicateLogin() {
        service.register("alice", "secret123");
        assertThrows(IllegalArgumentException.class, () -> service.register("alice", "other"));
    }

    @Test
    void rejectsWrongPassword() {
        service.register("alice", "secret123");
        assertThrows(IllegalArgumentException.class, () -> service.login("alice", "wrong"));
        assertFalse(service.isLoggedIn());
    }

    @Test
    void validatesLoginAndPassword() {
        assertThrows(IllegalArgumentException.class, () -> service.register("ab", "secret123"));
        assertThrows(IllegalArgumentException.class, () -> service.register("user!", "secret123"));
        assertThrows(IllegalArgumentException.class, () -> service.register("alice", "123"));
    }

    @Test
    void logoutClosesSession() {
        service.register("alice", "secret123");
        service.login("alice", "secret123");
        service.logout();

        assertFalse(service.isLoggedIn());
        assertThrows(IllegalStateException.class, session::requireWallet);
    }
}
