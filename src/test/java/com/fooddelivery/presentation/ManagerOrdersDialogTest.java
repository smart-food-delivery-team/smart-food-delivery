package com.fooddelivery.presentation;

import static com.fooddelivery.presentation.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;

import javax.swing.*;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.fooddelivery.domain.*;
import com.fooddelivery.service.PaymentService;

public class ManagerOrdersDialogTest {

    @Test
    void tableShowsScheduledTimesAndActionsRequireSelection()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();

                f.order();
                f.scheduled();

                ManagerOrdersDialog dialog =
                        new ManagerOrdersDialog(
                                null,
                                f.orders,
                                f.assignmentService,
                                f.orderService);

                JTable table =
                        components(dialog, JTable.class).get(0);

                assertEquals(2, table.getRowCount());

                assertEquals(
                        "2026-11-05 12:00",
                        table.getValueAt(1, 4));

                assertEquals(
                        "Not assigned",
                        table.getValueAt(0, 10));

                assertFalse(table.isCellEditable(0, 0));

                click(dialog, "Assign Driver");
                click(dialog, "Update Status");
                click(dialog, "Record Cash Payment");

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Select an order first.",
                                "Operation Failed",
                                JOptionPane.ERROR_MESSAGE),
                        times(3));

                click(dialog, "Refresh");

                assertEquals(2, table.getRowCount());

                click(dialog, "Close");

                assertFalse(dialog.isDisplayable());
            }
        });
    }

    @Test
    void bothStrategiesAssignDriverAndStatusUpdateRefreshesTable()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();

                Order first = f.order();
                Order second = f.order();

                f.drivers.add(new CarDriver(
                        "d2", "Omar",
                        4, 0, 40, 50, 30));

                ManagerOrdersDialog dialog =
                        new ManagerOrdersDialog(
                                null,
                                f.orders,
                                f.assignmentService,
                                f.orderService);

                JTable table =
                        components(dialog, JTable.class).get(0);

                table.setRowSelectionInterval(0, 0);

                click(dialog, "Assign Driver");

                assertEquals(
                        "d1",
                        first.getAssignedDriver().getId());

                assertEquals(
                        "Ahmad",
                        table.getValueAt(0, 10));

                table.setRowSelectionInterval(1, 1);

                components(dialog, JComboBox.class).get(0)
                        .setSelectedIndex(1);

                click(dialog, "Assign Driver");

                assertEquals(
                        "d2",
                        second.getAssignedDriver().getId());

                table.setRowSelectionInterval(0, 0);

                click(dialog, "Update Status");

                assertEquals(
                        OrderStatus.CONFIRMED,
                        first.getStatus());

                assertEquals(
                        OrderStatus.CONFIRMED,
                        table.getValueAt(0, 5));

                table.setRowSelectionInterval(0, 0);

                components(dialog, JComboBox.class).get(1)
                        .setSelectedItem(OrderStatus.DELIVERED);

                click(dialog, "Update Status");

                assertEquals(
                        OrderStatus.CONFIRMED,
                        first.getStatus());
            }
        });
    }

    @Test
    void cashPaymentHandlesCancelInvalidInputAndSuccessfulReceipt()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();
                Order order = f.order();

                ManagerOrdersDialog dialog =
                        new ManagerOrdersDialog(
                                null,
                                f.orders,
                                f.assignmentService,
                                f.orderService);

                JTable table =
                        components(dialog, JTable.class).get(0);

                table.setRowSelectionInterval(0, 0);

                messages.when(
                        () -> JOptionPane.showInputDialog(
                                eq(dialog),
                                any(Object.class),
                                eq("Cash Payment"),
                                eq(JOptionPane.QUESTION_MESSAGE)))
                        .thenReturn(null, "abc", " 40.00 ");

                click(dialog, "Record Cash Payment");

                assertEquals(
                        PaymentStatus.UNPAID,
                        order.getPaymentStatus());

                click(dialog, "Record Cash Payment");

                assertEquals(
                        PaymentStatus.UNPAID,
                        order.getPaymentStatus());

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Enter a valid amount, for example 30.00.",
                                "Operation Failed",
                                JOptionPane.ERROR_MESSAGE));

                click(dialog, "Record Cash Payment");

                assertEquals(
                        PaymentStatus.PAID,
                        order.getPaymentStatus());

                assertEquals(
                        0,
                        new BigDecimal("8.50").compareTo(
                                order.getPayment().getChange()));

                assertEquals(
                        PaymentStatus.PAID,
                        table.getValueAt(0, 7));
            }
        });
    }

    @Test
    void paymentServiceFailureIsDisplayedAndDoesNotMarkOrderPaid()
            throws Exception {

        onEdt(() -> {
            try (MockedStatic<JOptionPane> messages =
                    mockStatic(JOptionPane.class)) {

                Fixture f = new Fixture();
                Order order = f.order();

                PaymentService payments =
                        mock(PaymentService.class);

                when(payments.pay(
                        eq(order.getId()),
                        any(BigDecimal.class)))
                        .thenThrow(
                                new IllegalStateException(
                                        "Payment unavailable"));

                ManagerOrdersDialog dialog =
                        new ManagerOrdersDialog(
                                null,
                                f.orders,
                                f.assignmentService,
                                f.orderService,
                                payments);

                components(dialog, JTable.class).get(0)
                        .setRowSelectionInterval(0, 0);

                messages.when(
                        () -> JOptionPane.showInputDialog(
                                eq(dialog),
                                any(Object.class),
                                eq("Cash Payment"),
                                eq(JOptionPane.QUESTION_MESSAGE)))
                        .thenReturn("40.00");

                click(dialog, "Record Cash Payment");

                verify(payments).pay(
                        order.getId(),
                        new BigDecimal("40.00"));

                assertEquals(
                        PaymentStatus.UNPAID,
                        order.getPaymentStatus());

                messages.verify(
                        () -> JOptionPane.showMessageDialog(
                                dialog,
                                "Payment unavailable",
                                "Operation Failed",
                                JOptionPane.ERROR_MESSAGE));
            }
        });
    }
}