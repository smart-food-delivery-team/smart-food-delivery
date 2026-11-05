package com.fooddelivery.presentation;

import static com.fooddelivery.presentation.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import javax.swing.*;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.fooddelivery.domain.*;

public class CustomerOrdersDialogTest {

    @Test
    void tableShowsOrderTypesDriverAndReadOnlyCells()
            throws Exception {

        onEdt(() -> {
            Fixture f = new Fixture();

            Order standard = f.order();

            standard.assignDriver(
                    f.drivers.findById("d1").orElseThrow());

            f.scheduled();

            CustomerOrdersDialog dialog =
                    new CustomerOrdersDialog(
                            null, f.customer, f.orderService);

            JTable table =
                    components(dialog, JTable.class).get(0);

            assertEquals(2, table.getRowCount());

            assertEquals(
                    OrderType.STANDARD,
                    table.getValueAt(0, 2));

            assertEquals("Ahmad", table.getValueAt(0, 7));

            assertEquals(
                    OrderType.SCHEDULED,
                    table.getValueAt(1, 2));

            assertEquals(
                    "2026-11-05 12:00",
                    table.getValueAt(1, 3));

            assertEquals(
                    "Not assigned",
                    table.getValueAt(1, 7));

            assertFalse(table.isCellEditable(0, 0));

            click(dialog, "Refresh");

            assertEquals(2, table.getRowCount());

            click(dialog, "Close");

            assertFalse(dialog.isDisplayable());
        });
    }

    @Test
    void cancellationRequiresSelectionAndConfirmationThenRefreshesStatus()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();
                Order order = f.order();

                CustomerOrdersDialog dialog =
                        new CustomerOrdersDialog(
                                null, f.customer, f.orderService);

                JTable table =
                        components(dialog, JTable.class).get(0);

                click(dialog, "Cancel Order");

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Select an order first.",
                                "No Order Selected",
                                JOptionPane.WARNING_MESSAGE));

                assertEquals(
                        OrderStatus.PENDING,
                        order.getStatus());

                table.setRowSelectionInterval(0, 0);

                messages.when(
                        () -> JOptionPane.showConfirmDialog(
                                dialog,
                                "Cancel the selected order?",
                                "Confirm Cancellation",
                                JOptionPane.YES_NO_OPTION))
                        .thenReturn(JOptionPane.NO_OPTION);

                click(dialog, "Cancel Order");

                assertEquals(
                        OrderStatus.PENDING,
                        order.getStatus());

                messages.when(
                        () -> JOptionPane.showConfirmDialog(
                                dialog,
                                "Cancel the selected order?",
                                "Confirm Cancellation",
                                JOptionPane.YES_NO_OPTION))
                        .thenReturn(JOptionPane.YES_OPTION);

                click(dialog, "Cancel Order");

                assertEquals(
                        OrderStatus.CANCELLED,
                        order.getStatus());

                assertEquals(
                        OrderStatus.CANCELLED,
                        table.getValueAt(0, 4));
            }
        });
    }

    @Test
    void rejectedCancellationDisplaysServiceError()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();
                Order order = f.order();

                f.orderService.confirmOrder(order);
                f.orderService.startPreparing(order);

                CustomerOrdersDialog dialog =
                        new CustomerOrdersDialog(
                                null, f.customer, f.orderService);

                components(dialog, JTable.class).get(0)
                        .setRowSelectionInterval(0, 0);

                messages.when(
                        () -> JOptionPane.showConfirmDialog(
                                dialog,
                                "Cancel the selected order?",
                                "Confirm Cancellation",
                                JOptionPane.YES_NO_OPTION))
                        .thenReturn(JOptionPane.YES_OPTION);

                click(dialog, "Cancel Order");

                assertEquals(
                        OrderStatus.PREPARING,
                        order.getStatus());

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                eq(dialog),
                                anyString(),
                                eq("Cannot Cancel Order"),
                                eq(JOptionPane.ERROR_MESSAGE)));
            }
        });
    }

    @Test
    void emptyOrderListDisplaysZeroRows()
            throws Exception {

        onEdt(() -> {
            Fixture f = new Fixture();

            CustomerOrdersDialog dialog =
                    new CustomerOrdersDialog(
                            null, f.customer, f.orderService);

            assertEquals(
                    0,
                    components(dialog, JTable.class).get(0)
                            .getRowCount());

            assertTrue(
                    components(dialog, JLabel.class).stream()
                            .anyMatch(label ->
                                    "Number of orders: 0"
                                            .equals(label.getText())));
        });
    }
}