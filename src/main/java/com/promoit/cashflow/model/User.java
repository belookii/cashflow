package com.promoit.cashflow.model;

/** Зарегистрированный пользователь приложения. */
public final class User {

    private final String login;
    private final String salt;
    private final String passwordHash;

    public User(String login, String salt, String passwordHash) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Логин не может быть пустым");
        }
        if (salt == null || salt.isBlank() || passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Неполные данные учётной записи");
        }
        this.login = login.trim();
        this.salt = salt;
        this.passwordHash = passwordHash;
    }

    public String login() {
        return login;
    }

    public String salt() {
        return salt;
    }

    public String passwordHash() {
        return passwordHash;
    }
}
