package com.promoit.cashflow.infra;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.promoit.cashflow.core.UserStore;
import com.promoit.cashflow.infra.dto.UserData;
import com.promoit.cashflow.model.User;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Файловое хранилище пользователей с кэшем в памяти. */
public final class JsonUserStore implements UserStore {

    private final Path file;
    private final ObjectMapper mapper;
    private final Map<String, User> users = new LinkedHashMap<>();

    public JsonUserStore(Path file, ObjectMapper mapper) {
        this.file = file;
        this.mapper = mapper;
        load();
    }

    @Override
    public void save(User user) {
        users.put(user.login(), user);
        flush();
    }

    @Override
    public Optional<User> find(String login) {
        return login == null ? Optional.empty() : Optional.ofNullable(users.get(login.trim()));
    }

    @Override
    public boolean exists(String login) {
        return login != null && users.containsKey(login.trim());
    }

    @Override
    public List<User> findAll() {
        return List.copyOf(users.values());
    }

    @Override
    public void flush() {
        List<UserData> data = new ArrayList<>();
        users.values().stream()
                .sorted(Comparator.comparing(User::login))
                .forEach(user -> data.add(new UserData(user.login(), user.salt(), user.passwordHash())));
        try {
            Files.createDirectories(file.getParent());
            mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), data);
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сохранить пользователей: " + file, exception);
        }
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            List<UserData> data = mapper.readValue(file.toFile(), new TypeReference<List<UserData>>() { });
            for (UserData item : data) {
                if (item != null && item.login() != null) {
                    users.put(item.login(), new User(item.login(), item.salt(), item.passwordHash()));
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось загрузить пользователей: " + file, exception);
        }
    }
}
