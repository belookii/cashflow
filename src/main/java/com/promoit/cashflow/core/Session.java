package com.promoit.cashflow.core;

import com.promoit.cashflow.model.User;
import com.promoit.cashflow.model.Wallet;

/** Текущая сессия авторизованного пользователя. */
public final class Session {

    private User user;
    private Wallet wallet;

    public void login(User user, Wallet wallet) {
        if (user == null || wallet == null) {
            throw new IllegalArgumentException("Не удалось открыть сессию");
        }
        this.user = user;
        this.wallet = wallet;
    }

    public void logout() {
        user = null;
        wallet = null;
    }

    public boolean isActive() {
        return user != null;
    }

    public User user() {
        return user;
    }

    public Wallet wallet() {
        return wallet;
    }

    public Wallet requireWallet() {
        if (!isActive()) {
            throw new IllegalStateException("Сначала выполните вход: login <логин> <пароль>");
        }
        return wallet;
    }

    public String requireLogin() {
        if (!isActive()) {
            throw new IllegalStateException("Сначала выполните вход: login <логин> <пароль>");
        }
        return user.login();
    }
}
