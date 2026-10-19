package com.fooddelivery.persistence;

import java.util.*;
import com.fooddelivery.domain.User;

public class UserRepository {

    private final Map<String, User> users = new HashMap<>();

    public void add(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User is required.");
        }

        if (users.containsKey(user.getUsername())) {
            throw new IllegalArgumentException(
                    "Username already exists.");
        }

        users.put(user.getUsername(), user);
    }

    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(users.get(username));
    }
}