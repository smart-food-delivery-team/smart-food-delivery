package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.RestaurantService;

public class OrderFrame extends JDialog {

    private static final long serialVersionUID = 1L;

    private final List<OrderItem> cart = new ArrayList<>();

    private final DefaultListModel<String> cartModel =
            new DefaultListModel<>();

    private final JLabel totalLabel = new JLabel("Total: 0.00");

    public OrderFrame(
            JFrame owner,
            User customer,
            Restaurant restaurant,
            RestaurantService restaurantService,
            OrderService orderService) {

        super(owner, true);

        setTitle("New Order - " + restaurant.getName());
        setSize(650, 500);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(owner);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        List<MenuItem> menu =
                restaurantService.getAvailableMenu(restaurant.getId());

        JComboBox<String> itemBox = new JComboBox<>();

        for (MenuItem item : menu) {
            itemBox.addItem(
                    item.getName() + " - " + item.getPrice());
        }

        JSpinner quantitySpinner = new JSpinner(
                new SpinnerNumberModel(1, 1, 100, 1));

        JButton addButton = new JButton("Add to Cart");

        JPanel selectionPanel =
                new JPanel(new GridLayout(2, 3, 10, 5));

        selectionPanel.add(new JLabel("Item"));
        selectionPanel.add(new JLabel("Quantity"));
        selectionPanel.add(new JLabel());

        selectionPanel.add(itemBox);
        selectionPanel.add(quantitySpinner);
        selectionPanel.add(addButton);

        mainPanel.add(selectionPanel, BorderLayout.NORTH);

        JList<String> cartList = new JList<>(cartModel);
        cartList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        JScrollPane cartScroll = new JScrollPane(cartList);
        cartScroll.setBorder(
                BorderFactory.createTitledBorder("Shopping Cart"));

        mainPanel.add(cartScroll, BorderLayout.CENTER);

        List<String> allowedZones = restaurant.getAllowedZones();

        JComboBox<String> zoneBox = new JComboBox<>(
                allowedZones.toArray(new String[0]));

        zoneBox.setSelectedIndex(-1);

        JTextField addressField = new JTextField();

        JButton removeButton = new JButton("Remove Selected");
        JButton placeButton = new JButton("Place Order");

        JPanel addressPanel =
                new JPanel(new GridLayout(2, 2, 10, 10));

        addressPanel.add(new JLabel("Delivery Zone:"));
        addressPanel.add(zoneBox);

        addressPanel.add(new JLabel("Street / Building:"));
        addressPanel.add(addressField);

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.add(removeButton);
        buttonsPanel.add(placeButton);

        JPanel detailsPanel =
                new JPanel(new BorderLayout(10, 10));

        detailsPanel.add(totalLabel, BorderLayout.NORTH);
        detailsPanel.add(addressPanel, BorderLayout.CENTER);
        detailsPanel.add(buttonsPanel, BorderLayout.SOUTH);

        mainPanel.add(detailsPanel, BorderLayout.SOUTH);

        addButton.addActionListener(event -> {
            int selectedIndex = itemBox.getSelectedIndex();

            if (selectedIndex == -1) {
                showError("Select an available item.");
                return;
            }

            try {
                quantitySpinner.commitEdit();

                int quantity =
                        ((Number) quantitySpinner.getValue()).intValue();

                OrderItem item = new OrderItem(
                        menu.get(selectedIndex), quantity);

                cart.add(item);
                refreshCart();

            } catch (java.text.ParseException error) {
                showError("Enter a valid whole-number quantity.");
            } catch (IllegalArgumentException error) {
                showError(error.getMessage());
            }
        });

        removeButton.addActionListener(event -> {
            int selectedIndex = cartList.getSelectedIndex();

            if (selectedIndex == -1) {
                showError("Select a cart item to remove.");
                return;
            }

            cart.remove(selectedIndex);
            refreshCart();
        });

        placeButton.addActionListener(event -> {
            try {
                String zone = (String) zoneBox.getSelectedItem();

                Order order = orderService.placeOrder(
                        customer,
                        restaurant.getId(),
                        cart,
                        zone,
                        addressField.getText());

                JOptionPane.showMessageDialog(
                        this,
                        "Order created successfully!"
                                + "\nOrder ID: " + order.getId()
                                + "\nStatus: " + order.getStatus()
                                + "\nTotal: "
                                + order.getTotal().toPlainString()
                                + "\nZone: " + order.getDeliveryZone()
                                + "\nAddress: "
                                + order.getDeliveryAddress(),
                        "Order Created",
                        JOptionPane.INFORMATION_MESSAGE);

                dispose();

            } catch (IllegalArgumentException error) {
                showError(error.getMessage());
            }
        });

        add(mainPanel);
    }

    private void refreshCart() {
        cartModel.clear();

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem item : cart) {
            cartModel.addElement(
                    item.getMenuItem().getName()
                            + " x " + item.getQuantity()
                            + " = "
                            + item.getSubtotal().toPlainString());

            total = total.add(item.getSubtotal());
        }

        totalLabel.setText("Total: " + total.toPlainString());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Order Error",
                JOptionPane.ERROR_MESSAGE);
    }
}