package com.fooddelivery.persistence;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public class TextFileStorage {

    private final Path filePath;

    public TextFileStorage(Path filePath) {
        if (filePath == null) {
            throw new IllegalArgumentException(
                    "File path is required.");
        }

        this.filePath = filePath.toAbsolutePath().normalize();
    }

    public List<String> readLines() {
        try {
            if (Files.notExists(filePath)) {
                return List.of();
            }

            return Files.readAllLines(
                    filePath,
                    StandardCharsets.UTF_8);

        } catch (IOException error) {
            throw new UncheckedIOException(
                    "Could not read file: " + filePath,
                    error);
        }
    }

    public void writeLines(List<String> lines) {
        if (lines == null
                || lines.stream().anyMatch(line -> line == null)) {

            throw new IllegalArgumentException(
                    "Lines must not be null or contain null values.");
        }

        Path temporaryFile = null;

        try {
            Path parent = filePath.getParent();
            Files.createDirectories(parent);

            temporaryFile = Files.createTempFile(
                    parent,
                    "food-delivery-",
                    ".tmp");

            Files.write(
                    temporaryFile,
                    lines,
                    StandardCharsets.UTF_8);

            try {
                Files.move(
                        temporaryFile,
                        filePath,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);

            } catch (AtomicMoveNotSupportedException error) {
                Files.move(
                        temporaryFile,
                        filePath,
                        StandardCopyOption.REPLACE_EXISTING);
            }

        } catch (IOException error) {
            throw new UncheckedIOException(
                    "Could not save file: " + filePath,
                    error);

        } finally {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException ignored) {
                    // A leftover temporary file does not affect saved data.
                }
            }
        }
    }
}