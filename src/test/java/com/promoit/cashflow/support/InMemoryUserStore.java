package com.promoit.cashflow.support;

import com.promoit.cashflow.core.UserStore;
import com.promoit.cashflow.model.User;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Тестовое хранилище пользователей в памяти. */
public final class InMemoryUserStore implements UserStore {

    private final Map<String, User> users = new LinkedHashMap<>();

    @Override
    public void save(User user) {
        users.put(user.login(), user);
    }

    @Override
    public Optional<User> find(String login) {
        return Optional.ofNullable(users.get(login));
    }

    @Override
    public boolean exists(String login) {
        return users.containsKey(login);
    }

    @Override
    public List<User> findAll() {
        return List.copyOf(users.values());
    }

    @Override
    public void flush() {
        // данные уже находятся в памяти
    }
}
