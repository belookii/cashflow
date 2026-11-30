package com.promoit.cashflow.core;

import com.promoit.cashflow.model.User;
import java.util.List;
import java.util.Optional;

/** Хранилище учётных записей (реализация может быть файловой и/или in-memory). */
public interface UserStore {

    void save(User user);

    Optional<User> find(String login);

    boolean exists(String login);

    List<User> findAll();

    void flush();
}
