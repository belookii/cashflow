package com.promoit.cashflow.core;

/** Регистрация, авторизация и выход пользователя. */
public interface AuthService {

    void register(String login, String password);

    void login(String login, String password);

    void logout();

    boolean isLoggedIn();

    String currentLogin();
}
