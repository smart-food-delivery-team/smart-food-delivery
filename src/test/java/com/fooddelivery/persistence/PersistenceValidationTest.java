package com.fooddelivery.persistence;

import static org.junit.jupiter.api.Assertions.*;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.fooddelivery.domain.*;

public class PersistenceValidationTest {

    @TempDir
    Path directory;

    @Test
    void textStorageRejectsMissingPathAndInvalidLines() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new TextFileStorage(null));

        TextFileStorage storage =
                new TextFileStorage(
                        directory.resolve("data.txt"));

        assertThrows(
                IllegalArgumentException.class,
                () -> storage.writeLines(null));

        assertThrows(
                IllegalArgumentException.class,
                () -> storage.writeLines(
                        Arrays.asList("valid", null)));
    }

    @Test
    void textStorageReadsMissingFileAndOverwritesUnicodeText() {
        TextFileStorage storage =
                new TextFileStorage(
                        directory.resolve("nested/data.txt"));

        assertTrue(storage.readLines().isEmpty());

        storage.writeLines(
                List.of("مرحبا", "second line"));

        assertEquals(
                List.of("مرحبا", "second line"),
                storage.readLines());

        storage.writeLines(List.of("replacement"));

        assertEquals(
                List.of("replacement"),
                storage.readLines());
    }

    @Test
    void storageReportsUnreadableAndUnwritablePaths()
            throws Exception {

        TextFileStorage directoryAsFile =
                new TextFileStorage(directory);

        assertThrows(
                UncheckedIOException.class,
                directoryAsFile::readLines);

        Path parentFile =
                directory.resolve("not-a-folder");

        Files.writeString(parentFile, "content");

        TextFileStorage storage =
                new TextFileStorage(
                        parentFile.resolve("data.txt"));

        assertThrows(
                UncheckedIOException.class,
                () -> storage.writeLines(List.of("data")));

        assertEquals(
                "content",
                Files.readString(parentFile));
    }

    @Test
    void repositoriesRejectNullEntriesAndDuplicateIdentities() {
        UserRepository users =
                new UserRepository();

        DriverRepository drivers =
                new DriverRepository();

        RestaurantRepository restaurants =
                new RestaurantRepository();

        OrderRepository orders =
                new OrderRepository();

        assertThrows(
                IllegalArgumentException.class,
                () -> users.add(null));

        assertThrows(
                IllegalArgumentException.class,
                () -> drivers.add(null));

        assertThrows(
                IllegalArgumentException.class,
                () -> restaurants.add(null));

        assertThrows(
                IllegalArgumentException.class,
                () -> orders.add(null));

        User user = new User(
                "customer", "password", UserRole.CUSTOMER);

        users.add(user);

        assertThrows(
                IllegalArgumentException.class,
                () -> users.add(user));

        Driver driver =
                new Driver("d1", "Ahmad", 0, 0, 30);

        drivers.add(driver);

        assertThrows(
                IllegalArgumentException.class,
                () -> drivers.add(driver));

        assertTrue(
                users.findByUsername("missing").isEmpty());

        assertThrows(
                IllegalArgumentException.class,
                () -> orders.findByCustomerUsername(" "));
    }

    @Test
    void unsupportedVersionsAreRejectedForEveryRepository()
            throws Exception {

        Path file = directory.resolve("invalid.txt");

        Files.writeString(file, "format.version=99\n");

        assertThrows(
                IllegalStateException.class,
                () -> new UserRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new RestaurantRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new DriverRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new OrderRepository(
                        file,
                        new UserRepository(),
                        new RestaurantRepository(),
                        new DriverRepository()));
    }

    @Test
    void missingPropertiesAreRejectedWithoutOverwritingOriginalFile()
            throws Exception {

        Path file = directory.resolve("invalid.txt");

        String original = "format.version=1\n";

        Files.writeString(file, original);

        assertThrows(
                IllegalStateException.class,
                () -> new UserRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new RestaurantRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new DriverRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new OrderRepository(
                        file,
                        new UserRepository(),
                        new RestaurantRepository(),
                        new DriverRepository()));

        assertEquals(
                original,
                Files.readString(file));
    }

    @Test
    void negativeCountsAreRejectedForEveryRepository()
            throws Exception {

        Path file = directory.resolve("invalid.txt");

        Files.writeString(
                file,
                "format.version=1\n"
                        + "password.algorithm=PBKDF2WithHmacSHA256\n"
                        + "password.iterations=210000\n"
                        + "user.count=-1\n"
                        + "restaurant.count=-1\n"
                        + "driver.count=-1\n"
                        + "order.count=-1\n");

        assertThrows(
                IllegalStateException.class,
                () -> new UserRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new RestaurantRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new DriverRepository(file));

        assertThrows(
                IllegalStateException.class,
                () -> new OrderRepository(
                        file,
                        new UserRepository(),
                        new RestaurantRepository(),
                        new DriverRepository()));
    }

    @Test
    void fileSaveFailureRollsBackNewEntries()
            throws Exception {

        Path file = directory.resolve("blocked.txt");

        UserRepository users =
                new UserRepository(file);

        DriverRepository drivers =
                new DriverRepository(file);

        RestaurantRepository restaurants =
                new RestaurantRepository(file);

        Files.createDirectory(file);

        Files.writeString(
                file.resolve("keep.txt"),
                "do not replace");

        User user = new User(
                "customer", "password", UserRole.CUSTOMER);

        assertThrows(
                UncheckedIOException.class,
                () -> users.add(user));

        assertTrue(
                users.findByUsername("customer").isEmpty());

        assertThrows(
                UncheckedIOException.class,
                () -> drivers.add(
                        new Driver(
                                "d1", "Ahmad", 0, 0, 30)));

        assertTrue(drivers.findAll().isEmpty());

        assertThrows(
                UncheckedIOException.class,
                () -> restaurants.add(
                        new Restaurant(
                                "r1", "Pizza", true)));

        assertTrue(restaurants.findAll().isEmpty());
    }
}