package com.promoit.cashflow.infra.dto;

/** DTO операции для файлового хранения и экспорта. */
public record TransactionData(String id, String type, String category, String amount,
                              String date, String description) {
}
