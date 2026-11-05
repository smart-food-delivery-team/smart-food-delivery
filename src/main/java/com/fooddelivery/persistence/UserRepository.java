package com.fooddelivery.persistence;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;

public class UserRepository {

    private final Map<String, User> users =
            new LinkedHashMap<>();

    private final TextFileStorage storage;

    public UserRepository() {
        storage = null;
    }

    public UserRepository(Path filePath) {
        storage = new TextFileStorage(filePath);
        load();
    }

    public void add(User user) {
        if (user == null) {
            throw new IllegalArgumentException(
                    "User is required.");
        }

        if (users.containsKey(user.getUsername())) {
            throw new IllegalArgumentException(
                    "Username already exists.");
        }

        users.put(user.getUsername(), user);

        try {
            save();

        } catch (RuntimeException error) {
            users.remove(user.getUsername());
            throw error;
        }
    }

    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(users.get(username));
    }

    public void save() {
        if (storage == null) {
            return;
        }

        Properties data = new Properties();

        data.setProperty("format.version", "1");

        data.setProperty(
                "password.algorithm",
                "PBKDF2WithHmacSHA256");

        data.setProperty("password.iterations", "210000");

        data.setProperty(
                "user.count",
                Integer.toString(users.size()));

        int index = 0;

        for (User user : users.values()) {
            String prefix = "user." + index + ".";

            data.setProperty(
                    prefix + "username",
                    user.getUsername());

            data.setProperty(
                    prefix + "role",
                    user.getRole().name());

            data.setProperty(
                    prefix + "salt",
                    user.getPasswordSaltBase64());

            data.setProperty(
                    prefix + "hash",
                    user.getPasswordHashBase64());

            index++;
        }

        try {
            StringWriter writer = new StringWriter();

            data.store(
                    writer,
                    "Smart Food Delivery - Users");

            storage.writeLines(
                    writer.toString().lines().toList());

        } catch (IOException error) {
            throw new UncheckedIOException(
                    "Could not prepare user data.",
                    error);
        }
    }

    private void load() {
        List<String> lines = storage.readLines();

        if (lines.isEmpty()) {
            return;
        }

        Properties data = new Properties();

        try {
            data.load(new StringReader(
                    String.join("\n", lines)));

            if (!"1".equals(required(data, "format.version"))) {
                throw new IllegalArgumentException(
                        "Unsupported user file version.");
            }

            if (!"PBKDF2WithHmacSHA256".equals(
                    required(data, "password.algorithm"))
                    || !"210000".equals(
                            required(data, "password.iterations"))) {

                throw new IllegalArgumentException(
                        "Unsupported password hashing settings.");
            }

            int count = Integer.parseInt(
                    required(data, "user.count"));

            if (count < 0) {
                throw new IllegalArgumentException(
                        "User count must not be negative.");
            }

            Map<String, User> loadedUsers =
                    new LinkedHashMap<>();

            for (int index = 0; index < count; index++) {
                String prefix = "user." + index + ".";

                User user = User.fromStoredCredentials(
                        required(data, prefix + "username"),
                        UserRole.valueOf(
                                required(data, prefix + "role")),
                        required(data, prefix + "salt"),
                        required(data, prefix + "hash"));

                if (loadedUsers.putIfAbsent(
                        user.getUsername(), user) != null) {

                    throw new IllegalArgumentException(
                            "Duplicate username in file.");
                }
            }

            users.putAll(loadedUsers);

        } catch (IOException | IllegalArgumentException error) {
            throw new IllegalStateException(
                    "Could not load users. Check the user data file.",
                    error);
        }
    }

    private String required(
            Properties data,
            String key) {

        String value = data.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing user property: " + key);
        }

        return value;
    }
}