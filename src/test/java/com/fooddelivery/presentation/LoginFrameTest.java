package com.fooddelivery.presentation;

import static com.fooddelivery.presentation.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import javax.swing.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import com.fooddelivery.service.AuthService;
import com.fooddelivery.service.SmtpEmailService;

public class LoginFrameTest {

    @Test
    void failedLoginDisplaysErrorAndClearsPassword()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();

                AuthService authentication =
                        mock(AuthService.class);

                when(authentication.login(
                        "customer1", "wrong"))
                        .thenThrow(new IllegalArgumentException(
                                "Invalid username or password."));

                LoginFrame login = new LoginFrame(
                        authentication,
                        f.restaurantService,
                        f.orderService,
                        f.orders,
                        f.assignmentService);

                components(login, JTextField.class).get(0)
                        .setText("customer1");

                JPasswordField password =
                        components(login, JPasswordField.class).get(0);

                password.setText("wrong");

                click(login, "Login");

                verify(authentication).login(
                        "customer1", "wrong");

                assertEquals(
                        0,
                        password.getPassword().length);

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                login,
                                "Invalid username or password.",
                                "Login Failed",
                                JOptionPane.ERROR_MESSAGE));
            }
        });
    }

    @Test
    void customerLoginOpensHomeAndLogoutReturnsToLogin()
            throws Exception {

        onEdt(() -> {
            AtomicReference<Runnable> logout =
                    new AtomicReference<>();

            try (MockedConstruction<HomeFrame> homes =
                    mockConstruction(
                            HomeFrame.class,
                            (mock, context) ->
                                    logout.set(
                                            (Runnable) context.arguments()
                                                    .get(3)))) {

                Fixture f = new Fixture();

                AuthService authentication =
                        mock(AuthService.class);

                when(authentication.login(
                        "customer1", "customer123"))
                        .thenReturn(f.customer);

                LoginFrame login = new LoginFrame(
                        authentication,
                        f.restaurantService,
                        f.orderService,
                        f.orders,
                        f.assignmentService);

                components(login, JTextField.class).get(0)
                        .setText("customer1");

                JPasswordField password =
                        components(login, JPasswordField.class).get(0);

                password.setText("customer123");

                click(login, "Login");

                assertEquals(
                        1,
                        homes.constructed().size());

                verify(homes.constructed().get(0))
                        .setVisible(true);

                verify(
                        homes.constructed().get(0),
                        never())
                        .setJMenuBar(any());

                assertFalse(login.isVisible());

                assertEquals(
                        0,
                        password.getPassword().length);

                logout.get().run();

                assertTrue(login.isVisible());

                assertEquals(
                        "",
                        components(login, JTextField.class).get(0)
                                .getText());
            }
        });
    }

    @Test
    void managerLoginAddsManageOrdersMenuAndOpensDialog()
            throws Exception {

        onEdt(() -> {
            try (MockedConstruction<ManagerOrdersDialog> dialogs =
                    mockConstruction(ManagerOrdersDialog.class)) {

                Fixture f = new Fixture();

                AuthService authentication =
                        mock(AuthService.class);

                when(authentication.login(
                        "manager1", "manager123"))
                        .thenReturn(f.manager);

                LoginFrame login = new LoginFrame(
                        authentication,
                        f.restaurantService,
                        f.orderService,
                        f.orders,
                        f.assignmentService);

                components(login, JTextField.class).get(0)
                        .setText("manager1");

                components(login, JPasswordField.class).get(0)
                        .setText("manager123");

                click(login, "Login");

                HomeFrame home = Arrays.stream(Window.getWindows())
                        .filter(window -> window instanceof HomeFrame)
                        .map(window -> (HomeFrame) window)
                        .filter(Window::isVisible)
                        .findFirst()
                        .orElseThrow();

                assertEquals(
                        "Orders",
                        home.getJMenuBar().getMenu(0).getText());

                home.getJMenuBar().getMenu(0)
                        .getItem(0)
                        .doClick(0);

                assertEquals(
                        1,
                        dialogs.constructed().size());

                verify(dialogs.constructed().get(0))
                        .setVisible(true);
            }
        });
    }

    @Test
    void successfulStartupCreatesFilesAndAllowsCustomerLogin(
            @TempDir Path directory) throws Exception {

        onEdt(() -> {
            AtomicReference<List<?>> smtpArguments =
                    new AtomicReference<>();

            try (MockedStatic<JOptionPane> messages =
                        mockStatic(JOptionPane.class);

                 MockedConstruction<SmtpEmailService> emailServices =
                        mockConstruction(
                                SmtpEmailService.class,
                                (mock, context) ->
                                        smtpArguments.set(
                                                context.arguments()));

                 MockedConstruction<HomeFrame> homes =
                        mockConstruction(HomeFrame.class)) {

                LoginFrame.startApplication(
                        directory,
                        validEnvironment()::get);

                messages.verifyNoInteractions();

                assertEquals(
                        1,
                        emailServices.constructed().size());

                assertEquals(
                        List.of(
                                "smtp.gmail.com",
                                587,
                                "sender@example.com",
                                "testpassword"),
                        smtpArguments.get());

                assertTrue(
                        Files.isRegularFile(
                                directory.resolve("users.txt")));

                assertTrue(
                        Files.isRegularFile(
                                directory.resolve("restaurants.txt")));

                assertTrue(
                        Files.isRegularFile(
                                directory.resolve("drivers.txt")));

                assertTrue(
                        Files.isRegularFile(
                                directory.resolve("orders.txt")));

                LoginFrame login = visibleLoginFrame();

                components(login, JTextField.class).get(0)
                        .setText("customer1");

                components(login, JPasswordField.class).get(0)
                        .setText("customer123");

                click(login, "Login");

                assertEquals(
                        1,
                        homes.constructed().size());

                verify(homes.constructed().get(0))
                        .setVisible(true);

                assertFalse(login.isVisible());

                verifyNoInteractions(
                        emailServices.constructed().get(0));
            }
        });
    }

    @Test
    void restartingPreservesExistingDataAndAllowsManagerLogin(
            @TempDir Path directory) throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                        mockStatic(JOptionPane.class);

                 MockedConstruction<SmtpEmailService> emailServices =
                        mockConstruction(SmtpEmailService.class);

                 MockedConstruction<HomeFrame> homes =
                        mockConstruction(HomeFrame.class)) {

                Map<String, String> environment =
                        validEnvironment();

                LoginFrame.startApplication(
                        directory,
                        environment::get);

                messages.verifyNoInteractions();

                List<String> filenames = List.of(
                        "users.txt",
                        "restaurants.txt",
                        "drivers.txt",
                        "orders.txt");

                Map<String, byte[]> originalFiles =
                        new HashMap<>();

                for (String filename : filenames) {
                    originalFiles.put(
                            filename,
                            readFile(directory.resolve(filename)));
                }

                visibleLoginFrame().dispose();

                LoginFrame.startApplication(
                        directory,
                        environment::get);

                messages.verifyNoInteractions();

                assertEquals(
                        2,
                        emailServices.constructed().size());

                for (String filename : filenames) {
                    assertArrayEquals(
                            originalFiles.get(filename),
                            readFile(directory.resolve(filename)),
                            filename + " should remain unchanged");
                }

                LoginFrame login = visibleLoginFrame();

                components(login, JTextField.class).get(0)
                        .setText("manager1");

                components(login, JPasswordField.class).get(0)
                        .setText("manager123");

                click(login, "Login");

                assertEquals(
                        1,
                        homes.constructed().size());

                HomeFrame home = homes.constructed().get(0);

                verify(home).setVisible(true);

                ArgumentCaptor<JMenuBar> menu =
                        ArgumentCaptor.forClass(JMenuBar.class);

                verify(home).setJMenuBar(menu.capture());

                assertEquals(
                        "Orders",
                        menu.getValue().getMenu(0).getText());
            }
        });
    }

    @Test
    void startupFailureDisplaysGenericMessageAndLogsOnlyErrorType(
            @TempDir Path directory) throws Exception {

        onEdt(() -> {
            Logger logger =
                    Logger.getLogger(LoginFrame.class.getName());

            Handler handler = mock(Handler.class);

            Level previousLevel = logger.getLevel();

            boolean previousParentHandlers =
                    logger.getUseParentHandlers();

            logger.addHandler(handler);
            logger.setLevel(Level.ALL);
            logger.setUseParentHandlers(false);

            try (MockedStatic<JOptionPane> messages =
                        mockStatic(JOptionPane.class);

                 MockedConstruction<SmtpEmailService> emailServices =
                        mockConstruction(SmtpEmailService.class)) {

                LoginFrame.startApplication(
                        directory,
                        name -> {
                            throw new IllegalStateException(
                                    "Private SMTP configuration details");
                        });

                verifyStartupError(messages);

                messages.verifyNoMoreInteractions();

                ArgumentCaptor<LogRecord> records =
                        ArgumentCaptor.forClass(LogRecord.class);

                verify(handler).publish(records.capture());

                LogRecord record = records.getValue();

                assertEquals(
                        Level.SEVERE,
                        record.getLevel());

                assertEquals(
                        "Application startup failed. Error type: {0}",
                        record.getMessage());

                assertNull(record.getThrown());

                assertArrayEquals(
                        new Object[] {"IllegalStateException"},
                        record.getParameters());

                assertTrue(
                        emailServices.constructed().isEmpty());

                assertFalse(
                        Files.exists(directory.resolve("users.txt")));

            } finally {
                logger.removeHandler(handler);
                logger.setLevel(previousLevel);
                logger.setUseParentHandlers(previousParentHandlers);
            }
        });
    }

    @Test
    void missingOrBlankEmailSettingsPreventStartup(
            @TempDir Path directory) throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                        mockStatic(JOptionPane.class);

                 MockedConstruction<SmtpEmailService> emailServices =
                        mockConstruction(SmtpEmailService.class)) {

                List<String> requiredSettings = List.of(
                        "MAIL_USERNAME",
                        "MAIL_APP_PASSWORD",
                        "CUSTOMER_EMAIL");

                for (String setting : requiredSettings) {
                    Map<String, String> missing =
                            validEnvironment();

                    missing.remove(setting);

                    LoginFrame.startApplication(
                            directory,
                            missing::get);

                    verifyStartupError(messages);
                    messages.clearInvocations();

                    Map<String, String> blank =
                            validEnvironment();

                    blank.put(setting, "   ");

                    LoginFrame.startApplication(
                            directory,
                            blank::get);

                    verifyStartupError(messages);
                    messages.clearInvocations();
                }

                assertTrue(
                        emailServices.constructed().isEmpty());

                assertFalse(
                        Files.exists(directory.resolve("users.txt")));

                assertTrue(
                        Arrays.stream(Window.getWindows())
                                .noneMatch(window ->
                                        window instanceof LoginFrame
                                                && window.isVisible()));
            }
        });
    }

    private static Map<String, String> validEnvironment() {
        Map<String, String> environment = new HashMap<>();

        environment.put(
                "MAIL_USERNAME",
                " sender@example.com ");

        environment.put(
                "MAIL_APP_PASSWORD",
                " test pass word ");

        environment.put(
                "CUSTOMER_EMAIL",
                " customer@example.com ");

        return environment;
    }

    private static LoginFrame visibleLoginFrame() {
        return Arrays.stream(Window.getWindows())
                .filter(window -> window instanceof LoginFrame)
                .map(window -> (LoginFrame) window)
                .filter(Window::isVisible)
                .findFirst()
                .orElseThrow();
    }

    private static void verifyStartupError(
            MockedStatic<JOptionPane> messages) {

        messages.verify(
                () -> JOptionPane.showMessageDialog(
                        null,
                        "Could not start the application.\n"
                                + "Please check the application configuration "
                                + "or contact the administrator.",
                        "Startup Failed",
                        JOptionPane.ERROR_MESSAGE));
    }
    private static byte[] readFile(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (java.io.IOException error) {
            throw new AssertionError(
                    "Could not read test file: " + file,
                    error);
        }
    }
}