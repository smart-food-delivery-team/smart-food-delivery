package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.persistence.UserRepository;

public class AuthServiceTest {

    private AuthService authService;

    @BeforeEach
    void setUp() {
        UserRepository repository = new UserRepository();

        repository.add(new User(
                "customer1", "customer123", UserRole.CUSTOMER));

        repository.add(new User(
                "manager1", "manager123", UserRole.MANAGER));

        authService = new AuthService(repository);
    }

    @Test
    void customerCanLoginWithValidCredentials() {
        User user = authService.login("customer1", "customer123");

        assertEquals("customer1", user.getUsername());
        assertEquals(UserRole.CUSTOMER, user.getRole());
    }

    @Test
    void managerCanLoginWithValidCredentials() {
        User user = authService.login("manager1", "manager123");

        assertEquals("manager1", user.getUsername());
        assertEquals(UserRole.MANAGER, user.getRole());
    }

    @Test
    void wrongPasswordIsRejected() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> authService.login("customer1", "wrong"));

        assertEquals(
                "Invalid username or password.",
                error.getMessage());
    }

    @Test
    void unknownUsernameIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login("unknown", "customer123"));
    }

    @Test
    void blankUsernameIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login("   ", "customer123"));
    }

    @Test
    void blankPasswordIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login("customer1", "   "));
    }

    @Test
    void nullUsernameIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(null, "customer123"));
    }

    @Test
    void nullPasswordIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login("customer1", null));
    }
}