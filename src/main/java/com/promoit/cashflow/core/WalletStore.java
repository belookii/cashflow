package com.promoit.cashflow.core;

import com.promoit.cashflow.model.Wallet;

/** Хранилище кошельков: загрузка при авторизации и сохранение при выходе. */
public interface WalletStore {

    Wallet load(String login);

    void save(String login, Wallet wallet);

    void flush();
}
