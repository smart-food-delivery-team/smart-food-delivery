package com.fooddelivery.presentation;

import java.awt.BorderLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.User;
import com.fooddelivery.service.OrderService;

public class CustomerOrdersDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public CustomerOrdersDialog(
            JFrame owner,
            User customer,
            OrderService orderService) {

        super(owner, "My Orders", true);

        setSize(800, 350);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(owner);

        String[] columns = {
                "Order ID",
                "Restaurant",
                "Status",
                "Total",
                "Delivery Address"
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Order order : orderService.getCustomerOrders(customer)) {
            model.addRow(new Object[] {
                    order.getId(),
                    order.getRestaurant().getName(),
                    order.getStatus(),
                    order.getTotal().toPlainString(),
                    order.getDeliveryAddress()
            });
        }

        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JLabel countLabel = new JLabel(
                "Number of orders: " + model.getRowCount());

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(event -> dispose());

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(countLabel, BorderLayout.WEST);
        bottomPanel.add(closeButton, BorderLayout.EAST);

        panel.add(bottomPanel, BorderLayout.SOUTH);

        add(panel);
    }
}