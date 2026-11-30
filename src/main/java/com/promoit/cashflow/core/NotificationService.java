package com.promoit.cashflow.core;

/** Канал уведомлений пользователя (предупреждения и информационные сообщения). */
public interface NotificationService {

    void info(String message);

    void warn(String message);
}
