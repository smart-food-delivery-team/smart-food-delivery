package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderType;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.ScheduledOrder;
import com.fooddelivery.domain.User;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.RestaurantService;
import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class OrderFrame extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final BigDecimal EXPRESS_FEE =
            new BigDecimal("3.00");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
                    .withResolverStyle(ResolverStyle.STRICT);

    private final OrderService orderService;

    private final DeliveryFeeStrategy deliveryStrategy =
            new DistanceBasedDeliveryFeeStrategy();

    private final List<OrderItem> cart = new ArrayList<>();

    private final DefaultListModel<String> cartModel =
            new DefaultListModel<>();

    private final JComboBox<String> zoneBox;

    private final JComboBox<OrderType> typeBox =
            new JComboBox<>(OrderType.values());

    private final JComboBox<String> pricingBox =
            new JComboBox<>(new String[] {
                    "Regular Pricing",
                    "Discount (-5.00 when food subtotal >= 30.00)"
            });

    private final JTextField scheduleField =
            new JTextField();

    private final JLabel subtotalLabel = new JLabel();
    private final JLabel deliveryFeeLabel = new JLabel();
    private final JLabel expressFeeLabel = new JLabel();
    private final JLabel totalLabel = new JLabel();

    public OrderFrame(
            JFrame owner,
            User customer,
            Restaurant restaurant,
            RestaurantService restaurantService,
            OrderService orderService) {

        super(owner, true);

        this.orderService = orderService;

        setTitle("New Order - " + restaurant.getName());
        setSize(850, 700);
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

        zoneBox = new JComboBox<>(
                restaurant.getAllowedZones().toArray(new String[0]));

        zoneBox.setSelectedIndex(-1);

        JTextField addressField = new JTextField();

        scheduleField.setText(
                LocalDateTime.now().plusHours(2).format(DATE_FORMAT));

        JPanel informationPanel =
                new JPanel(new GridLayout(5, 2, 8, 8));

        informationPanel.setBorder(
                BorderFactory.createTitledBorder(
                        "Delivery and Order Information"));

        informationPanel.add(new JLabel("Delivery Zone:"));
        informationPanel.add(zoneBox);

        informationPanel.add(new JLabel("Street / Building:"));
        informationPanel.add(addressField);

        informationPanel.add(new JLabel("Order Type:"));
        informationPanel.add(typeBox);

        informationPanel.add(new JLabel("Standard Order Pricing:"));
        informationPanel.add(pricingBox);

        informationPanel.add(
                new JLabel("Scheduled Time (yyyy-MM-dd HH:mm):"));

        informationPanel.add(scheduleField);

        JPanel billingPanel =
                new JPanel(new GridLayout(4, 1, 5, 5));

        billingPanel.setBorder(
                BorderFactory.createTitledBorder("Billing Details"));

        billingPanel.add(subtotalLabel);
        billingPanel.add(deliveryFeeLabel);
        billingPanel.add(expressFeeLabel);
        billingPanel.add(totalLabel);

        JPanel detailsPanel = new JPanel(new BorderLayout(10, 10));
        detailsPanel.add(informationPanel, BorderLayout.CENTER);
        detailsPanel.add(billingPanel, BorderLayout.SOUTH);

        JButton removeButton = new JButton("Remove Selected");
        JButton placeButton = new JButton("Place Order");

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.add(removeButton);
        buttonsPanel.add(placeButton);

        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
        bottomPanel.add(detailsPanel, BorderLayout.CENTER);
        bottomPanel.add(buttonsPanel, BorderLayout.SOUTH);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        addButton.addActionListener(event -> {
            int index = itemBox.getSelectedIndex();

            if (index == -1) {
                showError("Select an available item.");
                return;
            }

            try {
                quantitySpinner.commitEdit();

                int quantity =
                        ((Number) quantitySpinner.getValue()).intValue();

                cart.add(new OrderItem(menu.get(index), quantity));

                refreshCart();

            } catch (java.text.ParseException error) {
                showError("Enter a valid whole-number quantity.");

            } catch (IllegalArgumentException error) {
                showError(error.getMessage());
            }
        });

        removeButton.addActionListener(event -> {
            int index = cartList.getSelectedIndex();

            if (index == -1) {
                showError("Select a cart item to remove.");
                return;
            }

            cart.remove(index);
            refreshCart();
        });

        zoneBox.addActionListener(event -> refreshCart());
        pricingBox.addActionListener(event -> refreshCart());

        typeBox.addActionListener(event -> {
            updateControls();
            refreshCart();
        });

        placeButton.addActionListener(event -> {
            try {
                String zone = (String) zoneBox.getSelectedItem();

                if (zone == null) {
                    throw new IllegalArgumentException(
                            "Please select a delivery zone.");
                }

                OrderType type =
                        (OrderType) typeBox.getSelectedItem();

                Order order;

                switch (type) {
                    case EXPRESS:
                        order = orderService.placeExpressOrder(
                                customer,
                                restaurant.getId(),
                                cart,
                                zone,
                                addressField.getText(),
                                EXPRESS_FEE);
                        break;

                    case SCHEDULED:
                        LocalDateTime scheduledTime =
                                LocalDateTime.parse(
                                        scheduleField.getText().trim(),
                                        DATE_FORMAT);

                        order = orderService.placeScheduledOrder(
                                customer,
                                restaurant.getId(),
                                cart,
                                zone,
                                addressField.getText(),
                                scheduledTime);
                        break;

                    default:
                        order = orderService.placeOrder(
                                customer,
                                restaurant.getId(),
                                cart,
                                zone,
                                addressField.getText(),
                                orderService.calculateDistanceForZone(zone),
                                deliveryStrategy,
                                selectedPricingStrategy());
                        break;
                }

                String message =
                        "Order created successfully!"
                                + "\nOrder ID: " + order.getId()
                                + "\nType: " + order.getOrderType()
                                + "\nStatus: " + order.getStatus()
                                + "\nSubtotal: "
                                + order.getSubtotal().toPlainString()
                                + "\nDelivery Fee: "
                                + order.getDeliveryFee().toPlainString()
                                + "\nExpress Fee: "
                                + (type == OrderType.EXPRESS
                                        ? EXPRESS_FEE.toPlainString()
                                        : "0.00")
                                + "\nFinal Total: "
                                + order.getTotal().toPlainString()
                                + "\nZone: " + order.getDeliveryZone()
                                + "\nAddress: "
                                + order.getDeliveryAddress();

                if (order instanceof ScheduledOrder scheduledOrder) {
                    message += "\nScheduled Time: "
                            + scheduledOrder.getScheduledDeliveryTime()
                                    .format(DATE_FORMAT);
                }

                JOptionPane.showMessageDialog(
                        this,
                        message,
                        "Order Created",
                        JOptionPane.INFORMATION_MESSAGE);

                dispose();

            } catch (DateTimeParseException error) {
                showError(
                        "Enter a valid date and time using yyyy-MM-dd HH:mm.");

            } catch (IllegalArgumentException
                    | IllegalStateException error) {

                showError(error.getMessage());
            }
        });

        add(mainPanel);

        updateControls();
        refreshCart();
    }

    private void updateControls() {
        OrderType type = (OrderType) typeBox.getSelectedItem();

        pricingBox.setEnabled(type == OrderType.STANDARD);
        scheduleField.setEnabled(type == OrderType.SCHEDULED);
    }

    private PricingStrategy selectedPricingStrategy() {
        OrderType type = (OrderType) typeBox.getSelectedItem();

        if (type == OrderType.EXPRESS) {
            return new PricingStrategy.FastDeliveryPricingStrategy(
                    EXPRESS_FEE);
        }

        if (type == OrderType.STANDARD
                && pricingBox.getSelectedIndex() == 1) {

            return new PricingStrategy.DiscountPricingStrategy(
                    new BigDecimal("5.00"),
                    new BigDecimal("30.00"));
        }

        return new PricingStrategy.RegularPricingStrategy();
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

        subtotalLabel.setText(
                "Subtotal: " + subtotal.toPlainString());

        OrderType type = (OrderType) typeBox.getSelectedItem();

        expressFeeLabel.setText(
                "Express Fee: "
                        + (type == OrderType.EXPRESS
                                ? EXPRESS_FEE.toPlainString()
                                : "0.00"));

        String zone = (String) zoneBox.getSelectedItem();

        if (zone == null) {
            deliveryFeeLabel.setText("Delivery Fee: select a zone");
            totalLabel.setText("Final Total: select a zone");
            return;
        }

        double distance =
                orderService.calculateDistanceForZone(zone);

        BigDecimal deliveryFee =
                deliveryStrategy.calculateDeliveryFee(distance);

        BigDecimal total = selectedPricingStrategy().applyPricing(
                subtotal, deliveryFee);

        deliveryFeeLabel.setText(
                "Delivery Fee: " + deliveryFee.toPlainString()
                        + " (" + distance + " km)");

        totalLabel.setText(
                "Final Total: " + total.toPlainString());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Order Error",
                JOptionPane.ERROR_MESSAGE);
    }
}