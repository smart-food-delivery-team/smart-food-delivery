package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Payment;
import com.fooddelivery.domain.ScheduledOrder;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.service.CashPaymentService;
import com.fooddelivery.service.DriverAssignmentService;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.PaymentService;
import com.fooddelivery.strategy.DriverSelectionStrategy;
import com.fooddelivery.strategy.FastestDriverStrategy;
import com.fooddelivery.strategy.NearestDriverStrategy;

public class ManagerOrdersDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    private final OrderRepository orderRepository;

    private final DefaultTableModel model =
            new DefaultTableModel(
                    new String[] {
                            "Order ID",
                            "Customer",
                            "Restaurant",
                            "Type",
                            "Scheduled Time",
                            "Status",
                            "Total",
                            "Payment",
                            "Distance (km)",
                            "Item Quantity",
                            "Driver",
                            "Driver Type"
                    },
                    0) {

                private static final long serialVersionUID = 1L;

                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    public ManagerOrdersDialog(
            JFrame owner,
            OrderRepository orderRepository,
            DriverAssignmentService assignmentService,
            OrderService orderService) {

        this(
                owner,
                orderRepository,
                assignmentService,
                orderService,
                new CashPaymentService(orderRepository));
    }

    public ManagerOrdersDialog(
            JFrame owner,
            OrderRepository orderRepository,
            DriverAssignmentService assignmentService,
            OrderService orderService,
            PaymentService paymentService) {

        super(owner, "Manage Orders", true);

        this.orderRepository = orderRepository;

        setSize(1200, 540);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(owner);

        JTable table = new JTable(model);

        table.setFillsViewportHeight(true);
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        for (int column = 0;
                column < table.getColumnCount();
                column++) {

            table.getColumnModel().getColumn(column)
                    .setPreferredWidth(125);
        }

        table.getColumnModel().getColumn(0)
                .setPreferredWidth(280);

        table.getColumnModel().getColumn(4)
                .setPreferredWidth(170);

        table.getColumnModel().getColumn(5)
                .setPreferredWidth(160);

        table.getColumnModel().getColumn(11)
                .setPreferredWidth(170);

        JComboBox<String> strategyBox = new JComboBox<>(
                new String[] {
                        "Nearest Driver",
                        "Fastest Arrival"
                });

        JButton assignButton = new JButton("Assign Driver");

        assignButton.addActionListener(event -> {
            try {
                Order order = getSelectedOrder(table);

                DriverSelectionStrategy strategy;

                if (strategyBox.getSelectedIndex() == 0) {
                    strategy = new NearestDriverStrategy();
                } else {
                    strategy = new FastestDriverStrategy();
                }

                Driver driver = assignmentService.assignDriver(
                        order.getId(), strategy);

                refreshTable();

                JOptionPane.showMessageDialog(
                        this,
                        "Assigned driver: " + driver.getName()
                                + "\nType: " + driver.getType()
                                + "\nDelivery distance: "
                                + order.getDeliveryDistanceKm() + " km"
                                + "\nItem quantity: "
                                + order.getTotalItemQuantity());

            } catch (IllegalArgumentException
                    | IllegalStateException error) {

                showError(error.getMessage());
            }
        });

        JComboBox<OrderStatus> statusBox = new JComboBox<>(
                new OrderStatus[] {
                        OrderStatus.CONFIRMED,
                        OrderStatus.PREPARING,
                        OrderStatus.READY,
                        OrderStatus.OUT_FOR_DELIVERY,
                        OrderStatus.DELIVERED
                });

        JButton updateButton = new JButton("Update Status");

        updateButton.addActionListener(event -> {
            try {
                Order order = getSelectedOrder(table);

                OrderStatus nextStatus =
                        (OrderStatus) statusBox.getSelectedItem();

                orderService.updateOrderStatus(order, nextStatus);

                refreshTable();

                JOptionPane.showMessageDialog(
                        this,
                        "Order status updated to " + nextStatus);

            } catch (IllegalArgumentException
                    | IllegalStateException error) {

                showError(error.getMessage());
            }
        });

        JButton payButton = new JButton("Record Cash Payment");

        payButton.addActionListener(event -> {
            try {
                Order order = getSelectedOrder(table);

                String input = JOptionPane.showInputDialog(
                        this,
                        "Amount due: "
                                + order.getTotal().toPlainString()
                                + "\nEnter cash received:",
                        "Cash Payment",
                        JOptionPane.QUESTION_MESSAGE);

                if (input == null) {
                    return;
                }

                BigDecimal amountReceived;

                try {
                    amountReceived = new BigDecimal(input.trim());

                } catch (NumberFormatException error) {
                    showError(
                            "Enter a valid amount, for example 30.00.");
                    return;
                }

                Payment payment = paymentService.pay(
                        order.getId(), amountReceived);

                refreshTable();

                JOptionPane.showMessageDialog(
                        this,
                        "Payment recorded successfully!"
                                + "\nPayment ID: " + payment.getId()
                                + "\nAmount due: "
                                + payment.getAmountDue().toPlainString()
                                + "\nCash received: "
                                + payment.getAmountReceived().toPlainString()
                                + "\nChange: "
                                + payment.getChange().toPlainString(),
                        "Payment Receipt",
                        JOptionPane.INFORMATION_MESSAGE);

            } catch (IllegalArgumentException
                    | IllegalStateException error) {

                showError(error.getMessage());
            }
        });

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(event -> refreshTable());

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(event -> dispose());

        JPanel assignmentPanel = new JPanel();
        assignmentPanel.add(new JLabel("Driver Strategy:"));
        assignmentPanel.add(strategyBox);
        assignmentPanel.add(assignButton);

        JPanel statusPanel = new JPanel();
        statusPanel.add(new JLabel("Next Status:"));
        statusPanel.add(statusBox);
        statusPanel.add(updateButton);

        JPanel paymentPanel = new JPanel();
        paymentPanel.add(payButton);

        JPanel navigationPanel = new JPanel();
        navigationPanel.add(refreshButton);
        navigationPanel.add(closeButton);

        JPanel controlsPanel =
                new JPanel(new GridLayout(4, 1, 5, 5));

        controlsPanel.add(assignmentPanel);
        controlsPanel.add(statusPanel);
        controlsPanel.add(paymentPanel);
        controlsPanel.add(navigationPanel);

        JPanel mainPanel = new JPanel(
                new BorderLayout(10, 10));

        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        mainPanel.add(
                new JScrollPane(table),
                BorderLayout.CENTER);

        mainPanel.add(controlsPanel, BorderLayout.SOUTH);

        add(mainPanel);

        refreshTable();
    }

    private Order getSelectedOrder(JTable table) {
        int selectedRow = table.getSelectedRow();

        if (selectedRow == -1) {
            throw new IllegalArgumentException(
                    "Select an order first.");
        }

        int modelRow = table.convertRowIndexToModel(selectedRow);

        String orderId = (String) model.getValueAt(modelRow, 0);

        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found."));
    }

    private void refreshTable() {
        model.setRowCount(0);

        for (Order order : orderRepository.findAll()) {
            Driver driver = order.getAssignedDriver();

            String scheduledTime = "-";

            if (order instanceof ScheduledOrder scheduledOrder) {
                scheduledTime =
                        scheduledOrder.getScheduledDeliveryTime()
                                .format(DATE_FORMAT);
            }

            model.addRow(new Object[] {
                    order.getId(),
                    order.getCustomer().getUsername(),
                    order.getRestaurant().getName(),
                    order.getOrderType(),
                    scheduledTime,
                    order.getStatus(),
                    order.getTotal().toPlainString(),
                    order.getPaymentStatus(),
                    order.getDeliveryDistanceKm(),
                    order.getTotalItemQuantity(),
                    driver == null
                            ? "Not assigned"
                            : driver.getName(),
                    driver == null
                            ? "-"
                            : driver.getType()
            });
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Operation Failed",
                JOptionPane.ERROR_MESSAGE);
    }
}