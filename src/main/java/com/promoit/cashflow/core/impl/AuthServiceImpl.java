package com.promoit.cashflow.core.impl;

import com.promoit.cashflow.core.AuthService;
import com.promoit.cashflow.core.NotificationService;
import com.promoit.cashflow.core.PasswordHasher;
import com.promoit.cashflow.core.Session;
import com.promoit.cashflow.core.UserStore;
import com.promoit.cashflow.core.WalletStore;
import com.promoit.cashflow.model.User;
import java.util.Optional;

/** Реализация авторизации на основе хранилищ пользователей и кошельков. */
public final class AuthServiceImpl implements AuthService {

    private final UserStore userStore;
    private final WalletStore walletStore;
    private final Session session;
    private final PasswordHasher hasher;
    private final NotificationService notifications;

    public AuthServiceImpl(UserStore userStore, WalletStore walletStore, Session session,
                           PasswordHasher hasher, NotificationService notifications) {
        this.userStore = userStore;
        this.walletStore = walletStore;
        this.session = session;
        this.hasher = hasher;
        this.notifications = notifications;
    }

    @Override
    public void register(String login, String password) {
        String normalizedLogin = validateLogin(login);
        validatePassword(password);
        if (userStore.exists(normalizedLogin)) {
            throw new IllegalArgumentException("Пользователь уже существует: " + normalizedLogin);
        }
        String salt = hasher.generateSalt();
        User user = new User(normalizedLogin, salt, hasher.hash(password, salt));
        userStore.save(user);
        walletStore.save(normalizedLogin, walletStore.load(normalizedLogin));
        notifications.info("Пользователь зарегистрирован: " + normalizedLogin + ". Выполните login.");
    }

    @Override
    public void login(String login, String password) {
        String normalizedLogin = login == null ? "" : login.trim();
        Optional<User> found = userStore.find(normalizedLogin);
        if (found.isEmpty() || password == null
                || !hasher.matches(password, found.get().salt(), found.get().passwordHash())) {
            throw new IllegalArgumentException("Неверный логин или пароль");
        }
        session.login(found.get(), walletStore.load(normalizedLogin));
        notifications.info("Добро пожаловать, " + normalizedLogin + "!");
    }

    @Override
    public void logout() {
        if (!session.isActive()) {
            throw new IllegalStateException("Вы не вошли в систему");
        }
        String login = session.requireLogin();
        session.logout();
        notifications.info("Выход выполнен: " + login);
    }

    @Override
    public boolean isLoggedIn() {
        return session.isActive();
    }

    @Override
    public String currentLogin() {
        return session.isActive() ? session.requireLogin() : "—";
    }

    private String validateLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Логин не может быть пустым");
        }
        String normalized = login.trim();
        if (!normalized.matches("[A-Za-z0-9_-]{3,30}")) {
            throw new IllegalArgumentException("Логин: от 3 до 30 символов, только латинские буквы, цифры, _ и -");
        }
        return normalized;
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Пароль должен содержать минимум 4 символа");
        }
    }
}
