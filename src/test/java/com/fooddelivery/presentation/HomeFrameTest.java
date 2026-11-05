package com.fooddelivery.presentation;

import static com.fooddelivery.presentation.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import javax.swing.*;

import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
@SuppressWarnings("rawtypes")
public class HomeFrameTest {

    @Test
    void customerCanBrowseAvailableMenuAndClearSelection()
            throws Exception {

        onEdt(() -> {
            Fixture f = new Fixture();

            Runnable logout = mock(Runnable.class);

            HomeFrame home = new HomeFrame(
                    f.customer,
                    f.restaurantService,
                    f.orderService,
                    logout);

            List<JList> lists =
                    components(home, JList.class);

            assertEquals(
                    "Pizza Palace",
                    lists.get(0).getModel().getElementAt(0));

            lists.get(0).getSelectionModel()
                    .setValueIsAdjusting(true);

            lists.get(0).setSelectedIndex(0);

            lists.get(0).getSelectionModel()
                    .setValueIsAdjusting(false);

            assertEquals(
                    1,
                    lists.get(1).getModel().getSize());

            assertEquals(
                    "Pizza - 10.5",
                    lists.get(1).getModel().getElementAt(0));

            lists.get(0).clearSelection();

            assertEquals(
                    0,
                    lists.get(1).getModel().getSize());

            click(home, "Logout");

            verify(logout).run();

            assertFalse(home.isDisplayable());
        });
    }

    @Test
    void orderNavigationRequiresRestaurantAndOpensCorrectDialog()
            throws Exception {

        onEdt(() -> {
            try (
                    MockedStatic<JOptionPane> messages =
                            mockStatic(JOptionPane.class);

                    MockedConstruction<OrderFrame> orderDialogs =
                            mockConstruction(OrderFrame.class);

                    MockedConstruction<CustomerOrdersDialog> history =
                            mockConstruction(CustomerOrdersDialog.class)
            ) {

                Fixture f = new Fixture();

                HomeFrame home = new HomeFrame(
                        f.customer,
                        f.restaurantService,
                        f.orderService,
                        () -> {
                        });

                click(home, "New Order");

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                home,
                                "Select a restaurant first."));

                assertTrue(
                        orderDialogs.constructed().isEmpty());

                components(home, JList.class).get(0)
                        .setSelectedIndex(0);

                click(home, "New Order");

                assertEquals(
                        1,
                        orderDialogs.constructed().size());

                verify(orderDialogs.constructed().get(0))
                        .setVisible(true);

                click(home, "My Orders");

                assertEquals(
                        1,
                        history.constructed().size());

                verify(history.constructed().get(0))
                        .setVisible(true);
            }
        });
    }

    @Test
    void managerSeesDashboardAndCanLogout()
            throws Exception {

        onEdt(() -> {
            Fixture f = new Fixture();

            Runnable logout = mock(Runnable.class);

            HomeFrame home = new HomeFrame(
                    f.manager,
                    f.restaurantService,
                    f.orderService,
                    logout);

            assertTrue(
                    components(home, JList.class).isEmpty());

            assertTrue(
                    components(home, JLabel.class).stream()
                            .anyMatch(label ->
                                    label.getText()
                                            .contains("Manager Dashboard")));

            click(home, "Logout");

            verify(logout).run();
        });
    }
}