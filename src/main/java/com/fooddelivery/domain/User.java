package com.fooddelivery.domain;

/**
 * Represents a user account in the food delivery system.
 */
public class User {

    /** Unique username used to log in. */
    private final String username;

    /** Password used by the initial learning implementation. */
    private final String password;

    /** Account role: customer or manager. */
    private final UserRole role;

    /**
     * Creates a user account.
     *
     * @param username the nonblank login name
     * @param password the nonblank password
     * @param role the account role
     * @throws IllegalArgumentException if any required value is invalid
     */
    public User(String username, String password, UserRole role) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username must not be blank.");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password must not be blank.");
        }

        if (role == null) {
            throw new IllegalArgumentException(
                    "User role is required.");
        }

        this.username = username;
        this.password = password;
        this.role = role;
    }

    /**
     * Returns the username.
     *
     * @return the login name
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the account role.
     *
     * @return the user role
     */
    public UserRole getRole() {
        return role;
    }

    /**
     * Checks whether a supplied password matches this account.
     *
     * @param candidate the password to check
     * @return true if the password matches; otherwise false
     */
    public boolean matchesPassword(String candidate) {
        return password.equals(candidate);
    }
}