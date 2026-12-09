package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;

import com.fooddelivery.domain.ExpressOrder;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderType;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.ScheduledOrder;
import com.fooddelivery.domain.User;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.RestaurantService;
import com.fooddelivery.strategy.AutomaticPricingStrategy;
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

    private final PricingStrategy discountStrategy =
            new PricingStrategy.DiscountPricingStrategy(
                    new BigDecimal("5.00"),
                    new BigDecimal("30.00"));

    private final List<OrderItem> cart = new ArrayList<>();

    private final DefaultListModel<String> cartModel =
            new DefaultListModel<>();

    private final JComboBox<String> zoneBox;

    private final JComboBox<OrderType> typeBox =
            new JComboBox<>(OrderType.values());

    private final JTextField scheduleField = new JTextField();

    private final JLabel subtotalLabel = new JLabel();
    private final JLabel discountLabel = new JLabel();
    private final JLabel deliveryFeeLabel = new JLabel();
    private final JLabel peakFeeLabel = new JLabel();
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
        setSize(850, 750);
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
                new JPanel(new GridLayout(4, 2, 8, 8));

        informationPanel.setBorder(
                BorderFactory.createTitledBorder(
                        "Delivery and Order Information"));

        informationPanel.add(new JLabel("Delivery Zone:"));
        informationPanel.add(zoneBox);

        informationPanel.add(new JLabel("Street / Building:"));
        informationPanel.add(addressField);

        informationPanel.add(new JLabel("Order Type:"));
        informationPanel.add(typeBox);

        informationPanel.add(
                new JLabel("Scheduled Time (yyyy-MM-dd HH:mm):"));
        informationPanel.add(scheduleField);

        JPanel billingPanel =
                new JPanel(new GridLayout(6, 1, 5, 5));

        billingPanel.setBorder(
                BorderFactory.createTitledBorder(
                        "Estimated Bill - Automatic Pricing"));

        billingPanel.add(subtotalLabel);
        billingPanel.add(discountLabel);
        billingPanel.add(deliveryFeeLabel);
        billingPanel.add(peakFeeLabel);
        billingPanel.add(expressFeeLabel);
        billingPanel.add(totalLabel);

        JPanel detailsPanel = new JPanel(new BorderLayout(10, 10));
        detailsPanel.add(informationPanel, BorderLayout.CENTER);
        detailsPanel.add(billingPanel, BorderLayout.SOUTH);

        JButton removeButton = new JButton("Remove Selected");
        JButton refreshButton = new JButton("Refresh Price");
        JButton placeButton = new JButton("Place Order");

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.add(removeButton);
        buttonsPanel.add(refreshButton);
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

        refreshButton.addActionListener(event -> refreshCart());
        zoneBox.addActionListener(event -> refreshCart());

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
                                addressField.getText());
                        break;
                }

                showCreatedOrder(order);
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
        refreshcart();
    }

    private void updateControls() {
        OrderType type = (OrderType) typeBox.getSelectedItem();

        scheduleField.setEnabled(type == OrderType.SCHEDULED);
    }

    private BigDecimal discountedSubtotal(BigDecimal subtotal) {
        return discountStrategy.applyPricing(
                subtotal, BigDecimal.ZERO);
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

        BigDecimal discountedFood = discountedSubtotal(subtotal);
        BigDecimal discount = subtotal.subtract(discountedFood);

        OrderType type = (OrderType) typeBox.getSelectedItem();

        BigDecimal expressFee =
                type == OrderType.EXPRESS
                        ? EXPRESS_FEE
                        : BigDecimal.ZERO;

        subtotalLabel.setText(
                "Food Subtotal: " + money(subtotal));

        discountLabel.setText(
                "Automatic Discount: -" + money(discount));

        expressFeeLabel.setText(
                "Express Fee: " + money(expressFee));

        String zone = (String) zoneBox.getSelectedItem();

        if (zone == null || cart.isEmpty()) {
            String instruction = cart.isEmpty()
                    ? "add items"
                    : "select a zone";

            deliveryFeeLabel.setText(
                    "Delivery Fee: " + instruction);
            peakFeeLabel.setText(
                    "Peak-Hour Fee: " + instruction);
            totalLabel.setText(
                    "Estimated Total: " + instruction);
            return;
        }

        double distance =
                orderService.calculateDistanceForZone(zone);

        BigDecimal deliveryFee =
                deliveryStrategy.calculateDeliveryFee(distance);

        int currentHour = LocalTime.now().getHour();

        PricingStrategy automaticPricing =
                new AutomaticPricingStrategy(() -> currentHour);

        BigDecimal automaticTotal =
                automaticPricing.applyPricing(
                        subtotal, deliveryFee);

        BigDecimal peakFee = automaticTotal
                .subtract(discountedFood)
                .subtract(deliveryFee);

        BigDecimal total = automaticTotal.add(expressFee);

        deliveryFeeLabel.setText(
                "Delivery Fee: " + money(deliveryFee)
                        + " (" + distance + " km)");

        peakFeeLabel.setText(
                "Peak-Hour Fee: " + money(peakFee));

        totalLabel.setText(
                "Estimated Total: " + money(total));
    }
    private void refreshcart() {
        refreshCart();
    }

    private void showCreatedOrder(Order order) {
        BigDecimal discountedFood =
                discountedSubtotal(order.getSubtotal());

        BigDecimal discount =
                order.getSubtotal().subtract(discountedFood);

        BigDecimal expressFee = BigDecimal.ZERO;

        if (order instanceof ExpressOrder expressOrder) {
            expressFee = expressOrder.getExpressFee();
        }

        BigDecimal peakFee = order.getTotal()
                .subtract(discountedFood)
                .subtract(order.getDeliveryFee())
                .subtract(expressFee);
        
        String message =
                "Order created successfully!"
                        + "\nOrder ID: " + order.getId()
                        + "\nType: " + order.getOrderType()
                        + "\nStatus: " + order.getStatus()
                        + "\nFood Subtotal: " + money(order.getSubtotal())
                        + "\nAutomatic Discount: -" + money(discount)
                        + "\nDelivery Fee: " + money(order.getDeliveryFee())
                        + "\nPeak-Hour Fee: " + money(peakFee)                        + "\nExpress Fee: " + money(expressFee)
                        + "\nFinal Total: " + money(order.getTotal())
                        + "\nZone: " + order.getDeliveryZone()
                        + "\nAddress: " + order.getDeliveryAddress();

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
    }

    private String money(BigDecimal amount) {
        return amount.setScale(2).toPlainString();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Order Error",
                JOptionPane.ERROR_MESSAGE);
    }
}