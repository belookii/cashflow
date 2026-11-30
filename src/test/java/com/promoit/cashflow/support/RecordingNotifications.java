package com.promoit.cashflow.support;

import com.promoit.cashflow.core.NotificationService;
import java.util.ArrayList;
import java.util.List;

/** Записывающий канал уведомлений для тестов. */
public final class RecordingNotifications implements NotificationService {

    private final List<String> infos = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    @Override
    public void info(String message) {
        infos.add(message);
    }

    @Override
    public void warn(String message) {
        warnings.add(message);
    }

    public List<String> infos() {
        return List.copyOf(infos);
    }

    public List<String> warnings() {
        return List.copyOf(warnings);
    }

    public boolean containsWarning(String fragment) {
        return warnings.stream().anyMatch(message -> message.contains(fragment));
    }

    public boolean containsInfo(String fragment) {
        return infos.stream().anyMatch(message -> message.contains(fragment));
    }
}
