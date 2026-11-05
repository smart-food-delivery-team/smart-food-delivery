package com.fooddelivery.presentation;

import static com.fooddelivery.presentation.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.awt.Window;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.*;

import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import com.fooddelivery.service.AuthService;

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
                        .thenThrow(
                                new IllegalArgumentException(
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
}