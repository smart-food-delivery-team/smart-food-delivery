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
import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class OrderFrame extends JDialog {

    private static final long serialVersionUID = 1L;

    private final List<OrderItem> cart = new ArrayList<>();
    private final DefaultListModel<String> cartModel = new DefaultListModel<>();

    private JComboBox<String> zoneBox;
    private JComboBox<String> pricingBox;

    private final JLabel subtotalLabel = new JLabel("Subtotal: 0.00");
    private final JLabel deliveryFeeLabel = new JLabel("Delivery Fee: 5.00");
    private final JLabel totalLabel = new JLabel("Final Total: 0.00");

    public OrderFrame(
            JFrame owner,
            User customer,
            Restaurant restaurant,
            RestaurantService restaurantService,
            OrderService orderService) {

        super(owner, true);

        setTitle("New Order - " + restaurant.getName());
        setSize(750, 620);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(owner);

        JPanel mainPanel = new JPanel(new BorderLayout(12, 12));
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
        selectionPanel.add(new JLabel(""));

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
        zoneBox = new JComboBox<>(allowedZones.toArray(new String[0]));
        zoneBox.setSelectedIndex(-1);
        zoneBox.addActionListener(e -> refreshCart());

        JTextField addressField = new JTextField(15);

        String[] pricingOptions = {"Regular Pricing", "Fast Delivery (+3.00)", "Discount (-5.00)"};
        pricingBox = new JComboBox<>(pricingOptions);
        pricingBox.setSelectedIndex(0);
        pricingBox.addActionListener(e -> refreshCart());

        JPanel addressPanel =
                new JPanel(new GridLayout(3, 2, 8, 8));
        addressPanel.setBorder(BorderFactory.createTitledBorder("Delivery & Pricing Information"));
        addressPanel.add(new JLabel("Delivery Zone:"));
        addressPanel.add(zoneBox);
        addressPanel.add(new JLabel("Street / Building:"));
        addressPanel.add(addressField);
        addressPanel.add(new JLabel("Pricing Strategy:"));
        addressPanel.add(pricingBox);

        JPanel billingPanel = new JPanel(new GridLayout(3, 1, 4, 4));
        billingPanel.setBorder(BorderFactory.createTitledBorder("Billing Details"));
        billingPanel.add(subtotalLabel);
        billingPanel.add(deliveryFeeLabel);
        billingPanel.add(totalLabel);

        JPanel infoAndBillingPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        infoAndBillingPanel.add(addressPanel);
        infoAndBillingPanel.add(billingPanel);

        JButton removeButton = new JButton("Remove Selected");
        JButton placeButton = new JButton("Place Order");
        
        placeButton.setBackground(new java.awt.Color(46, 204, 113));
        placeButton.setForeground(java.awt.Color.WHITE);

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.add(removeButton);
        buttonsPanel.add(placeButton);

        JPanel southContainer = new JPanel(new BorderLayout(10, 10));
        southContainer.add(infoAndBillingPanel, BorderLayout.CENTER);
        southContainer.add(buttonsPanel, BorderLayout.SOUTH);

        mainPanel.add(southContainer, BorderLayout.SOUTH);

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
                if (zone == null || zone.isBlank()) {
                    throw new IllegalArgumentException("Please select a delivery zone.");
                }

                if (cart.isEmpty()) {
                    throw new IllegalArgumentException("Cart cannot be empty.");
                }

                double distance = getDistanceForZone(zone);
                DeliveryFeeStrategy deliveryStrategy = new DistanceBasedDeliveryFeeStrategy();

                PricingStrategy chosenPricingStrategy;
                String selectedPricing = (String) pricingBox.getSelectedItem();
                if (selectedPricing != null && selectedPricing.contains("Fast Delivery")) {
                    chosenPricingStrategy = new PricingStrategy.FastDeliveryPricingStrategy(BigDecimal.valueOf(3.00));
                } else if (selectedPricing != null && selectedPricing.contains("Discount")) {
                    BigDecimal minRequired = BigDecimal.valueOf(30.00);
                    if (subtotalValue < minRequired.doubleValue()) {
                        throw new IllegalArgumentException("Minimum order amount for discount is " + minRequired.toPlainString());
                    }
                    chosenPricingStrategy = new PricingStrategy.DiscountPricingStrategy(BigDecimal.valueOf(5.00), minRequired);
                } else {
                    chosenPricingStrategy = new PricingStrategy.RegularPricingStrategy();
                }

                Order order = new Order(
                        java.util.UUID.randomUUID().toString(),
                        customer,
                        restaurant,
                        cart,
                        zone,
                        addressField.getText(),
                        distance,
                        deliveryStrategy,
                        chosenPricingStrategy);

                double configuredMinimum = restaurant.getMinOrderAmount();
                if (order.getTotal().compareTo(BigDecimal.valueOf(configuredMinimum)) < 0) {
                    throw new IllegalArgumentException("Order total is less than the restaurant's minimum order amount (" + configuredMinimum + ").");
                }
               
                orderService.placeOrderDirectly(order);

                JOptionPane.showMessageDialog(
                        this,
                        "Order created successfully!"
                                + "\nOrder ID: " + order.getId()
                                + "\nStatus: " + order.getStatus()
                                + "\nSubtotal: " + order.getSubtotal().toPlainString()
                                + "\nDelivery Fee: " + order.getDeliveryFee().toPlainString()
                                + "\nTotal: " + order.getTotal().toPlainString()
                                + "\nZone: " + order.getDeliveryZone()
                                + "\nAddress: " + order.getDeliveryAddress(),
                        "Order Created",
                        JOptionPane.INFORMATION_MESSAGE);

                dispose();

            } catch (IllegalArgumentException error) {
                showError(error.getMessage());
            }
        });

        add(mainPanel);
    }

    private double subtotalValue = 0.0;

    private double getDistanceForZone(String zone) {
        if (zone == null) return 2.0;
        switch (zone.toLowerCase().trim()) {
            case "center":
            case "downtown":
                return 2.0;
            case "suburbs":
                return 5.0;
            case "outskirts":
            case "remote":
                return 8.0;
            default:
                return 3.0;
        }
    }

    private void refreshCart() {
        cartModel.clear();

        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderItem item : cart) {
            cartModel.addElement(
                    item.getMenuItem().getName()
                            + " x " + item.getQuantity()
                            + " = "
                            + item.getSubtotal().toPlainString());

            subtotal = subtotal.add(item.getSubtotal());
        }

        subtotalValue = subtotal.doubleValue();

        String selectedZone = zoneBox != null ? (String) zoneBox.getSelectedItem() : null;
        double distance = getDistanceForZone(selectedZone);

        DeliveryFeeStrategy deliveryStrategy = new DistanceBasedDeliveryFeeStrategy();
        BigDecimal deliveryFee = deliveryStrategy.calculateDeliveryFee(distance); 

        PricingStrategy pricingStrategy;
        String selectedPricing = pricingBox != null ? (String) pricingBox.getSelectedItem() : "Regular Pricing";

        if (selectedPricing != null && selectedPricing.contains("Fast Delivery")) {
            pricingStrategy = new PricingStrategy.FastDeliveryPricingStrategy(BigDecimal.valueOf(3.00));
        } else if (selectedPricing != null && selectedPricing.contains("Discount")) {
            pricingStrategy = new PricingStrategy.DiscountPricingStrategy(BigDecimal.valueOf(5.00), BigDecimal.valueOf(30.00));
        } else {
            pricingStrategy = new PricingStrategy.RegularPricingStrategy();
        }

        BigDecimal finalTotal = pricingStrategy.applyPricing(subtotal, deliveryFee);

        subtotalLabel.setText("Subtotal: " + subtotal.toPlainString());
        deliveryFeeLabel.setText("Delivery Fee: " + deliveryFee.toPlainString() + " (" + distance + " km)");
        totalLabel.setText("Final Total: " + finalTotal.toPlainString());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Order Error",
                JOptionPane.ERROR_MESSAGE);
    }
}