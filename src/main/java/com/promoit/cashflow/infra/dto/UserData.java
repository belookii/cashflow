package com.promoit.cashflow.infra.dto;

/** DTO учётной записи для файлового хранения. */
public record UserData(String login, String salt, String passwordHash) {
}
