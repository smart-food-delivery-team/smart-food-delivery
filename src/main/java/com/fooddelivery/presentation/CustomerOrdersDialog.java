package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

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

        setSize(850, 380);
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

        // جلب قائمة الطلبات وتخزينها للرجوع إليها عند الإلغاء
        List<Order> orders = orderService.getCustomerOrders(customer);
        refreshTable(model, orders);

        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JLabel countLabel = new JLabel(
                "Number of orders: " + model.getRowCount());

        // زر إلغاء الطلب
     // زر إلغاء الطلب
        JButton cancelButton = new JButton("Cancel Order");
        cancelButton.addActionListener(event -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(
                        this,
                        "Please select an order to cancel.",
                        "Warning",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            Order selectedOrder = orders.get(selectedRow);

            try {
                // استدعاء خدمة الإلغاء
                orderService.cancelOrder(selectedOrder);
                
                JOptionPane.showMessageDialog(
                        this,
                        "Order cancelled successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                // إعادة جلب الطلبات المحدثة من الـ Repository وتحديث الجدول فوراً
                orders.clear();
                orders.addAll(orderService.getCustomerOrders(customer));
                refreshTable(model, orders);
                table.repaint(); // إعادة رسم الجدول لضمان ظهور التغيير
                countLabel.setText("Number of orders: " + model.getRowCount());

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        this,
                        ex.getMessage(),
                        "Cannot Cancel Order",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

            
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(event -> dispose());

        // لوحة أزرار في الأسفل لتنسيق زر الإلغاء والإغلاق والعداد
        JPanel actionButtonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionButtonPanel.add(cancelButton);
        actionButtonPanel.add(closeButton);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(countLabel, BorderLayout.WEST);
        bottomPanel.add(actionButtonPanel, BorderLayout.EAST);

        panel.add(bottomPanel, BorderLayout.SOUTH);

        add(panel);
    }

    private void refreshTable(DefaultTableModel model, List<Order> orders) {
        model.setRowCount(0); // تفريغ الجدول أولاً
        for (Order order : orders) {
            model.addRow(new Object[] {
                    order.getId(),
                    order.getRestaurant().getName(),
                    order.getStatus(),
                    order.getTotal() != null ? order.getTotal().toPlainString() : "0.00",
                    order.getDeliveryAddress()
            });
        }
    }
}