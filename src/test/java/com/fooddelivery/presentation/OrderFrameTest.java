package com.fooddelivery.presentation;

import static com.fooddelivery.presentation.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalTime;

import javax.swing.*;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.fooddelivery.domain.*;
@SuppressWarnings("rawtypes")
public class OrderFrameTest {

    private OrderFrame open(Fixture f) {
        return new OrderFrame(
                null,
                f.customer,
                f.restaurant,
                f.restaurantService,
                f.orderService);
    }

    @Test
    void allOrderTypesUseAutomaticPricingAndSaveCorrectDetails()
            throws Exception {

        onEdt(() -> {
            LocalTime ten = LocalTime.of(10, 0);

            try (
                    MockedStatic<JOptionPane> messages =
                            mockStatic(JOptionPane.class);

                    MockedStatic<LocalTime> times =
                            mockStatic(
                                    LocalTime.class,
                                    CALLS_REAL_METHODS)
            ) {
                times.when(LocalTime::now).thenReturn(ten);

                for (OrderType type : OrderType.values()) {
                    Fixture f = new Fixture();
                    OrderFrame dialog = open(f);

                    JComboBox types = labelled(
                            dialog,
                            "Order Type:",
                            JComboBox.class);

                    types.setSelectedItem(type);

                    JTextField schedule = labelled(
                            dialog,
                            "Scheduled Time (yyyy-MM-dd HH:mm):",
                            JTextField.class);

                    assertEquals(
                            type == OrderType.SCHEDULED,
                            schedule.isEnabled());

                    schedule.setText("2026-11-05 12:00");

                    labelled(
                            dialog,
                            "Delivery Zone:",
                            JComboBox.class)
                            .setSelectedItem("Downtown");

                    labelled(
                            dialog,
                            "Street / Building:",
                            JTextField.class)
                            .setText("Main Street");

                    components(dialog, JSpinner.class).get(0)
                            .setValue(3);

                    click(dialog, "Add to Cart");
                    click(dialog, "Refresh Price");

                    assertTrue(
                            components(dialog, JLabel.class).stream()
                                    .anyMatch(label ->
                                            "Automatic Discount: -5.00"
                                                    .equals(label.getText())));

                    String expected =
                            type == OrderType.EXPRESS
                                    ? "34.50"
                                    : "31.50";

                    assertTrue(
                            components(dialog, JLabel.class).stream()
                                    .anyMatch(label ->
                                            ("Estimated Total: " + expected)
                                                    .equals(label.getText())));

                    click(dialog, "Place Order");

                    assertEquals(1, f.orders.findAll().size());

                    Order saved = f.orders.findAll().get(0);

                    assertEquals(type, saved.getOrderType());

                    assertEquals(
                            "Main Street",
                            saved.getDeliveryAddress());

                    assertEquals(
                            0,
                            new BigDecimal(expected)
                                    .compareTo(saved.getTotal()));

                    assertFalse(dialog.isDisplayable());
                }

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                any(),
                                contains("Order created successfully!"),
                                eq("Order Created"),
                                eq(JOptionPane.INFORMATION_MESSAGE)),
                        times(3));
            }
        });
    }

    @Test
    void cartSupportsAddingRemovingAndSelectionValidation()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();
                OrderFrame dialog = open(f);

                JList cart =
                        components(dialog, JList.class).get(0);

                click(dialog, "Remove Selected");

                assertEquals(0, cart.getModel().getSize());

                JComboBox menu =
                        components(dialog, JComboBox.class).get(0);

                assertEquals(1, menu.getItemCount());

                menu.setSelectedIndex(-1);

                click(dialog, "Add to Cart");

                assertEquals(0, cart.getModel().getSize());

                menu.setSelectedIndex(0);

                components(dialog, JSpinner.class).get(0)
                        .setValue(2);

                click(dialog, "Add to Cart");

                assertEquals(
                        "Pizza x 2 = 21.0",
                        cart.getModel().getElementAt(0));

                cart.setSelectedIndex(0);

                click(dialog, "Remove Selected");

                assertEquals(0, cart.getModel().getSize());

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Select an available item.",
                                "Order Error",
                                JOptionPane.ERROR_MESSAGE));

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Select a cart item to remove.",
                                "Order Error",
                                JOptionPane.ERROR_MESSAGE));
            }
        });
    }

    @Test
    void invalidQuantityDoesNotEnterCart()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();
                OrderFrame dialog = open(f);

                JSpinner spinner =
                        components(dialog, JSpinner.class).get(0);

                ((JSpinner.DefaultEditor) spinner.getEditor())
                        .getTextField()
                        .setText("abc");

                click(dialog, "Add to Cart");

                assertEquals(
                        0,
                        components(dialog, JList.class).get(0)
                                .getModel().getSize());

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Enter a valid whole-number quantity.",
                                "Order Error",
                                JOptionPane.ERROR_MESSAGE));
            }
        });
    }

    @Test
    void missingZoneAndEmptyCartAreRejected()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();
                OrderFrame dialog = open(f);

                click(dialog, "Place Order");

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Please select a delivery zone.",
                                "Order Error",
                                JOptionPane.ERROR_MESSAGE));

                labelled(
                        dialog,
                        "Delivery Zone:",
                        JComboBox.class)
                        .setSelectedItem("Downtown");

                labelled(
                        dialog,
                        "Street / Building:",
                        JTextField.class)
                        .setText("Main Street");

                click(dialog, "Place Order");

                assertTrue(f.orders.findAll().isEmpty());

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Order must contain at least one item.",
                                "Order Error",
                                JOptionPane.ERROR_MESSAGE));
            }
        });
    }

    @Test
    void invalidOrPastScheduleIsRejectedWithoutSaving()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();
                OrderFrame dialog = open(f);

                labelled(
                        dialog,
                        "Delivery Zone:",
                        JComboBox.class)
                        .setSelectedItem("Downtown");

                labelled(
                        dialog,
                        "Street / Building:",
                        JTextField.class)
                        .setText("Main Street");

                labelled(
                        dialog,
                        "Order Type:",
                        JComboBox.class)
                        .setSelectedItem(OrderType.SCHEDULED);

                components(dialog, JSpinner.class).get(0)
                        .setValue(2);

                click(dialog, "Add to Cart");

                JTextField schedule = labelled(
                        dialog,
                        "Scheduled Time (yyyy-MM-dd HH:mm):",
                        JTextField.class);

                schedule.setText("not a date");

                click(dialog, "Place Order");

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Enter a valid date and time using yyyy-MM-dd HH:mm.",
                                "Order Error",
                                JOptionPane.ERROR_MESSAGE));

                schedule.setText("2020-01-01 12:00");

                click(dialog, "Place Order");

                assertTrue(f.orders.findAll().isEmpty());

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Scheduled delivery time must be in the future.",
                                "Order Error",
                                JOptionPane.ERROR_MESSAGE));
            }
        });
    }
}