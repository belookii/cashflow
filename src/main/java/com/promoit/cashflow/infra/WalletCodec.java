package com.promoit.cashflow.infra;

import com.promoit.cashflow.model.Wallet;
import java.io.IOException;
import java.nio.file.Path;

/** Экспорт и импорт полного снимка кошелька. */
public interface WalletCodec {

    String format();

    void export(Wallet wallet, Path path) throws IOException;

    void importInto(Wallet wallet, Path path) throws IOException;
}
