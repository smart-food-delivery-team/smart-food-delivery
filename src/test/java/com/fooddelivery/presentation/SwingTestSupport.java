package com.fooddelivery.presentation;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.lang.reflect.InvocationTargetException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import com.fooddelivery.domain.*;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.*;
import com.fooddelivery.service.*;

final class SwingTestSupport {

    private SwingTestSupport() {
    }

    static void onEdt(Runnable action) throws Exception {
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    action.run();
                } finally {
                    for (Window window : Window.getWindows()) {
                        window.dispose();
                    }
                }
            });

        } catch (InvocationTargetException error) {
            throw new AssertionError(
                    "Swing test failed",
                    error.getCause());
        }
    }

    static <T extends Component> List<T> components(
            Container root,
            Class<T> type) {

        List<T> found = new ArrayList<>();

        for (Component component : root.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            }

            if (component instanceof Container child) {
                found.addAll(components(child, type));
            }
        }

        return found;
    }

    static JButton button(
            Container root,
            String text) {

        return components(root, JButton.class).stream()
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow();
    }

    static void click(
            Container root,
            String text) {

        button(root, text).doClick(0);
    }

    static <T extends Component> T labelled(
            Container root,
            String text,
            Class<T> type) {

        JLabel label = components(root, JLabel.class).stream()
                .filter(candidate -> text.equals(candidate.getText()))
                .findFirst()
                .orElseThrow();

        Component[] siblings =
                label.getParent().getComponents();

        for (int index = 0; index < siblings.length - 1; index++) {
            if (siblings[index] == label) {
                return type.cast(siblings[index + 1]);
            }
        }

        throw new AssertionError(
                "No input for label: " + text);
    }

    static final class Fixture {

        final User customer = new User(
                "customer1", "customer123", UserRole.CUSTOMER);

        final User manager = new User(
                "manager1", "manager123", UserRole.MANAGER);

        final Restaurant restaurant =
                new Restaurant("r1", "Pizza Palace", true);

        final MenuItem pizza =
                new MenuItem("m1", "Pizza", 10.5, true);

        final RestaurantRepository restaurants =
                new RestaurantRepository();

        final OrderRepository orders =
                new OrderRepository();

        final DriverRepository drivers =
                new DriverRepository();

        final NotificationManager notifications =
                new NotificationManager();

        final Clock clock = Clock.fixed(
                Instant.parse("2026-11-05T10:00:00Z"),
                ZoneOffset.UTC);

        final OrderService orderService;
        final RestaurantService restaurantService;
        final DriverAssignmentService assignmentService;

        Fixture() {
            restaurant.addMenuItem(pizza);

            restaurant.addMenuItem(
                    new MenuItem("m2", "Unavailable", 12, false));

            restaurants.add(restaurant);

            drivers.add(new BicycleDriver(
                    "d1", "Ahmad",
                    1, 0, 15, 5, 10));

            orderService = new OrderService(
                    orders,
                    restaurants,
                    notifications,
                    clock,
                    drivers);

            restaurantService =
                    new RestaurantService(restaurants);

            assignmentService = new DriverAssignmentService(
                    drivers,
                    orders,
                    notifications);
        }

        Order order() {
            return orderService.placeOrder(
                    customer,
                    "r1",
                    List.of(new OrderItem(pizza, 3)),
                    "Downtown",
                    "Main Street");
        }

        Order scheduled() {
            return orderService.placeScheduledOrder(
                    customer,
                    "r1",
                    List.of(new OrderItem(pizza, 2)),
                    "Downtown",
                    "Main Street",
                    java.time.LocalDateTime.now(clock).plusHours(2));
        }
    }
}