package com.promoit.cashflow.support;

import com.promoit.cashflow.core.WalletStore;
import com.promoit.cashflow.model.Wallet;
import java.util.LinkedHashMap;
import java.util.Map;

/** Тестовое хранилище кошельков в памяти. */
public final class InMemoryWalletStore implements WalletStore {

    private final Map<String, Wallet> wallets = new LinkedHashMap<>();

    @Override
    public Wallet load(String login) {
        return wallets.computeIfAbsent(login, Wallet::new);
    }

    @Override
    public void save(String login, Wallet wallet) {
        wallets.put(login, wallet);
    }

    @Override
    public void flush() {
        // данные уже находятся в памяти
    }
}
