package com.fooddelivery.presentation;

import static com.fooddelivery.presentation.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.awt.Window;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import javax.swing.*;

import org.junit.jupiter.api.Test;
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

                when(authentication.login("customer1", "wrong"))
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

                verify(authentication).login("customer1", "wrong");

                assertEquals(0, password.getPassword().length);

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
                            (mock, context) -> logout.set(
                                    (Runnable) context.arguments().get(3)))) {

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

                assertEquals(1, homes.constructed().size());

                verify(homes.constructed().get(0))
                        .setVisible(true);

                verify(homes.constructed().get(0), never())
                        .setJMenuBar(any());

                assertFalse(login.isVisible());
                assertEquals(0, password.getPassword().length);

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

                assertEquals(1, dialogs.constructed().size());

                verify(dialogs.constructed().get(0))
                        .setVisible(true);
            }
        });
    }

    @Test
    void startupFailureDisplaysGenericMessageAndLogsOnlyErrorType()
            throws Exception {

        onEdt(() -> {
            Logger logger = Logger.getLogger(
                    LoginFrame.class.getName());

            Handler handler = mock(Handler.class);
            Level previousLevel = logger.getLevel();
            boolean previousParentHandlers =
                    logger.getUseParentHandlers();

            logger.addHandler(handler);
            logger.setLevel(Level.ALL);
            logger.setUseParentHandlers(false);

            try (MockedStatic<JOptionPane> messages =
                        mockStatic(JOptionPane.class);
                 MockedStatic<SwingUtilities> swing =
                        mockStatic(
                                SwingUtilities.class,
                                CALLS_REAL_METHODS);
                 MockedConstruction<SmtpEmailService> emailServices =
                        mockConstruction(
                                SmtpEmailService.class,
                                (mock, context) -> {
                                    throw new IllegalStateException(
                                            "Private SMTP configuration details");
                                })) {

                swing.when(
                        () -> SwingUtilities.invokeLater(
                                any(Runnable.class)))
                        .thenAnswer(invocation -> {
                            Runnable task = invocation.getArgument(0);
                            task.run();
                            return null;
                        });

                LoginFrame.main(new String[0]);

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                null,
                                "Could not start the application.\n"
                                        + "Please check the application configuration "
                                        + "or contact the administrator.",
                                "Startup Failed",
                                JOptionPane.ERROR_MESSAGE));

                messages.verifyNoMoreInteractions();

                org.mockito.ArgumentCaptor<LogRecord> records =
                        org.mockito.ArgumentCaptor.forClass(
                                LogRecord.class);

                verify(handler).publish(records.capture());

                LogRecord record = records.getValue();

                assertEquals(Level.SEVERE, record.getLevel());

                assertEquals(
                        "Application startup failed. Error type: {0}",
                        record.getMessage());

                assertNull(record.getThrown());

                assertNotNull(record.getParameters());
                assertEquals(1, record.getParameters().length);

                String loggedType =
                        String.valueOf(record.getParameters()[0]);

                assertFalse(loggedType.isBlank());

                assertFalse(loggedType.contains(
                        "Private SMTP configuration details"));

                assertTrue(
                        emailServices.constructed().isEmpty(),
                        "Startup must stop before creating a usable email service.");

            } finally {
                logger.removeHandler(handler);
                logger.setLevel(previousLevel);
                logger.setUseParentHandlers(previousParentHandlers);
            }
        });
    }
}