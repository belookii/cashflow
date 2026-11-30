package com.promoit.cashflow.infra;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoit.cashflow.infra.dto.WalletData;
import com.promoit.cashflow.model.CategoryType;
import com.promoit.cashflow.model.Wallet;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Экспорт и импорт снимка кошелька в формате JSON. */
public final class JsonWalletCodec implements WalletCodec {

    private final ObjectMapper mapper;

    public JsonWalletCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public String format() {
        return "json";
    }

    @Override
    public void export(Wallet wallet, Path path) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        mapper.writerWithDefaultPrettyPrinter().writeValue(path.toFile(), WalletSerializer.toData(wallet));
    }

    @Override
    public void importInto(Wallet wallet, Path path) throws IOException {
        WalletData data = mapper.readValue(path.toFile(), WalletData.class);
        if (data != null && data.owner() != null && !data.owner().isBlank()
                && !data.owner().equals(wallet.ownerLogin())) {
            throw new IllegalArgumentException("Снимок принадлежит другому пользователю: " + data.owner());
        }
        Wallet loaded = WalletSerializer.fromData(data);
        wallet.replaceData(loaded.categories(CategoryType.INCOME),
                loaded.categories(CategoryType.EXPENSE),
                loaded.budgets(), loaded.transactions());
    }
}
