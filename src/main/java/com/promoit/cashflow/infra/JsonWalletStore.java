package com.promoit.cashflow.infra;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoit.cashflow.core.WalletStore;
import com.promoit.cashflow.infra.dto.WalletData;
import com.promoit.cashflow.model.Wallet;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Файловое хранилище кошельков с кэшем в памяти. */
public final class JsonWalletStore implements WalletStore {

    private final Path directory;
    private final ObjectMapper mapper;
    private final Map<String, Wallet> cache = new LinkedHashMap<>();

    public JsonWalletStore(Path directory, ObjectMapper mapper) {
        this.directory = directory;
        this.mapper = mapper;
    }

    @Override
    public Wallet load(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Не указан логин владельца кошелька");
        }
        String normalized = login.trim();
        Wallet cached = cache.get(normalized);
        if (cached != null) {
            return cached;
        }
        Path file = fileFor(normalized);
        final Wallet wallet;
        if (Files.exists(file)) {
            try {
                WalletData data = mapper.readValue(file.toFile(), WalletData.class);
                wallet = WalletSerializer.fromData(data);
                if (!wallet.ownerLogin().equals(normalized)) {
                    throw new IllegalStateException("Файл кошелька принадлежит другому пользователю: " + file);
                }
            } catch (IOException exception) {
                throw new IllegalStateException("Не удалось загрузить кошелёк: " + file, exception);
            }
        } else {
            wallet = new Wallet(normalized);
        }
        cache.put(normalized, wallet);
        return wallet;
    }

    @Override
    public void save(String login, Wallet wallet) {
        if (login == null || login.isBlank() || wallet == null) {
            throw new IllegalArgumentException("Не удалось сохранить кошелёк: не указаны данные");
        }
        cache.put(login.trim(), wallet);
        write(login.trim(), wallet);
    }

    @Override
    public void flush() {
        for (Map.Entry<String, Wallet> entry : cache.entrySet()) {
            write(entry.getKey(), entry.getValue());
        }
    }

    private void write(String login, Wallet wallet) {
        try {
            Files.createDirectories(directory);
            mapper.writerWithDefaultPrettyPrinter().writeValue(fileFor(login).toFile(),
                    WalletSerializer.toData(wallet));
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сохранить кошелёк пользователя " + login, exception);
        }
    }

    private Path fileFor(String login) {
        return directory.resolve(login + ".json");
    }
}
