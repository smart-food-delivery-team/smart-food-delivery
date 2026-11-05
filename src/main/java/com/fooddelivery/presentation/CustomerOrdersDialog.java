package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.ScheduledOrder;
import com.fooddelivery.domain.User;
import com.fooddelivery.service.OrderService;

public class CustomerOrdersDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    public CustomerOrdersDialog(
            JFrame owner,
            User customer,
            OrderService orderService) {

        super(owner, "My Orders", true);

        setSize(1150, 420);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(owner);

        String[] columns = {
                "Order ID",
                "Restaurant",
                "Type",
                "Scheduled Time",
                "Status",
                "Total",
                "Payment",
                "Driver",
                "Zone",
                "Address"
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0) {

            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        List<Order> orders = new ArrayList<>(
                orderService.getCustomerOrders(customer));

        JTable table = new JTable(model);

        table.setFillsViewportHeight(true);
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        for (int column = 0;
                column < table.getColumnCount();
                column++) {

            table.getColumnModel().getColumn(column)
                    .setPreferredWidth(130);
        }

        table.getColumnModel().getColumn(0)
                .setPreferredWidth(280);

        table.getColumnModel().getColumn(3)
                .setPreferredWidth(170);

        table.getColumnModel().getColumn(9)
                .setPreferredWidth(220);

        JLabel countLabel = new JLabel();

        Runnable reloadOrders = () -> {
            orders.clear();

            orders.addAll(
                    orderService.getCustomerOrders(customer));

            refreshTable(model, orders);

            countLabel.setText(
                    "Number of orders: " + orders.size());
        };

        JButton cancelButton = new JButton("Cancel Order");

        cancelButton.addActionListener(event -> {
            int selectedRow = table.getSelectedRow();

            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(
                        this,
                        "Select an order first.",
                        "No Order Selected",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            int modelRow =
                    table.convertRowIndexToModel(selectedRow);

            Order selectedOrder = orders.get(modelRow);

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Cancel the selected order?",
                    "Confirm Cancellation",
                    JOptionPane.YES_NO_OPTION);

            if (choice != JOptionPane.YES_OPTION) {
                return;
            }

            try {
                orderService.cancelOrder(selectedOrder);

                reloadOrders.run();

                JOptionPane.showMessageDialog(
                        this,
                        "Order cancelled successfully.");

            } catch (IllegalArgumentException
                    | IllegalStateException error) {

                JOptionPane.showMessageDialog(
                        this,
                        error.getMessage(),
                        "Cannot Cancel Order",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton refreshButton = new JButton("Refresh");

        refreshButton.addActionListener(
                event -> reloadOrders.run());

        JButton closeButton = new JButton("Close");

        closeButton.addActionListener(event -> dispose());

        JPanel buttonsPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttonsPanel.add(cancelButton);
        buttonsPanel.add(refreshButton);
        buttonsPanel.add(closeButton);

        JPanel bottomPanel = new JPanel(new BorderLayout());

        bottomPanel.add(countLabel, BorderLayout.WEST);
        bottomPanel.add(buttonsPanel, BorderLayout.EAST);

        JPanel mainPanel = new JPanel(
                new BorderLayout(10, 10));

        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        mainPanel.add(
                new JScrollPane(table), BorderLayout.CENTER);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        add(mainPanel);

        reloadOrders.run();
    }

    private void refreshTable(
            DefaultTableModel model,
            List<Order> orders) {

        model.setRowCount(0);

        for (Order order : orders) {
            String scheduledTime = "-";

            if (order instanceof ScheduledOrder scheduledOrder) {
                scheduledTime =
                        scheduledOrder.getScheduledDeliveryTime()
                                .format(DATE_FORMAT);
            }

            Driver driver = order.getAssignedDriver();

            model.addRow(new Object[] {
                    order.getId(),
                    order.getRestaurant().getName(),
                    order.getOrderType(),
                    scheduledTime,
                    order.getStatus(),
                    order.getTotal().toPlainString(),
                    order.getPaymentStatus(),
                    driver == null
                            ? "Not assigned"
                            : driver.getName(),
                    order.getDeliveryZone(),
                    order.getDeliveryAddress()
            });
        }
    }
}