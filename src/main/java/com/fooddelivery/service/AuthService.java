package com.fooddelivery.service;

import com.fooddelivery.domain.User;
import com.fooddelivery.persistence.UserRepository;

public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        if (userRepository == null) {
            throw new IllegalArgumentException(
                    "User repository is required.");
        }

        this.userRepository = userRepository;
    }

    public User login(String username, String password) {
        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Username and password are required.");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid username or password."));

        if (!user.matchesPassword(password)) {
            throw new IllegalArgumentException(
                    "Invalid username or password.");
        }

        return user;
    }
}