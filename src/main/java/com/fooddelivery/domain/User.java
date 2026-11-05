package com.fooddelivery.domain;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Represents a customer or manager account.
 * Stores a salted password hash instead of the original password.
 */
public class User {

    /** Number of iterations used to derive the password hash. */
    private static final int ITERATIONS = 210_000;

    /** Length of the derived hash in bits. */
    private static final int KEY_LENGTH = 256;

    /** Generates a random salt for each account. */
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Unique login name. */
    private final String username;

    /** Random salt used when hashing the password. */
    private final byte[] passwordSalt;

    /** Derived password hash. */
    private final byte[] passwordHash;

    /** Account role. */
    private final UserRole role;

    /**
     * Creates an account from a plain password.
     *
     * @param username nonblank login name
     * @param password nonblank password
     * @param role customer or manager role
     * @throws IllegalArgumentException if an argument is invalid
     */
    public User(
            String username,
            String password,
            UserRole role) {

        validateAccount(username, role);

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password must not be blank.");
        }

        this.username = username;
        this.role = role;

        passwordSalt = new byte[16];
        RANDOM.nextBytes(passwordSalt);

        passwordHash = hashPassword(password, passwordSalt);
    }

    /**
     * Restores an account from stored verification data.
     *
     * @param username login name
     * @param role account role
     * @param salt stored salt
     * @param hash stored password hash
     */
    private User(
            String username,
            UserRole role,
            byte[] salt,
            byte[] hash) {

        validateAccount(username, role);

        if (salt.length != 16 || hash.length != KEY_LENGTH / 8) {
            throw new IllegalArgumentException(
                    "Invalid stored password data.");
        }

        this.username = username;
        this.role = role;
        this.passwordSalt = salt.clone();
        this.passwordHash = hash.clone();
    }

    /**
     * Recreates a saved account without hashing its hash again.
     *
     * @param username saved login name
     * @param role saved account role
     * @param saltBase64 Base64 representation of the salt
     * @param hashBase64 Base64 representation of the hash
     * @return restored account
     * @throws IllegalArgumentException if saved data is invalid
     */
    public static User fromStoredCredentials(
            String username,
            UserRole role,
            String saltBase64,
            String hashBase64) {

        if (saltBase64 == null || hashBase64 == null) {
            throw new IllegalArgumentException(
                    "Stored password data is required.");
        }

        return new User(
                username,
                role,
                Base64.getDecoder().decode(saltBase64),
                Base64.getDecoder().decode(hashBase64));
    }

    /**
     * Validates the login name and account role.
     *
     * @param username login name
     * @param role account role
     */
    private static void validateAccount(
            String username,
            UserRole role) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username must not be blank.");
        }

        if (role == null) {
            throw new IllegalArgumentException(
                    "User role is required.");
        }
    }

    /**
     * Derives a password hash using PBKDF2.
     *
     * @param password password to hash
     * @param salt account salt
     * @return derived hash
     * @throws IllegalStateException if hashing is unavailable
     */
    private static byte[] hashPassword(
            String password,
            byte[] salt) {

        char[] characters = password.toCharArray();

        PBEKeySpec specification = new PBEKeySpec(
                characters,
                salt,
                ITERATIONS,
                KEY_LENGTH);

        Arrays.fill(characters, '\0');

        try {
            return SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(specification)
                    .getEncoded();

        } catch (GeneralSecurityException error) {
            throw new IllegalStateException(
                    "Could not verify account password.",
                    error);

        } finally {
            specification.clearPassword();
        }
    }

    /**
     * Returns the login name.
     *
     * @return username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the account role.
     *
     * @return customer or manager role
     */
    public UserRole getRole() {
        return role;
    }

    /**
     * Returns the salt for text-file storage.
     *
     * @return Base64-encoded salt
     */
    public String getPasswordSaltBase64() {
        return Base64.getEncoder().encodeToString(passwordSalt);
    }

    /**
     * Returns the password hash for text-file storage.
     *
     * @return Base64-encoded hash
     */
    public String getPasswordHashBase64() {
        return Base64.getEncoder().encodeToString(passwordHash);
    }

    /**
     * Checks a supplied password against the saved hash.
     *
     * @param candidate password to check
     * @return true when the password matches
     */
    public boolean matchesPassword(String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return false;
        }

        byte[] candidateHash =
                hashPassword(candidate, passwordSalt);

        try {
            return MessageDigest.isEqual(
                    passwordHash, candidateHash);

        } finally {
            Arrays.fill(candidateHash, (byte) 0);
        }
    }
}