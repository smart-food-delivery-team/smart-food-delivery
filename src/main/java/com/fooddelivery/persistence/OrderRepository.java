package com.fooddelivery.persistence;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.DriverStatus;
import com.fooddelivery.domain.ExpressOrder;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.OrderType;
import com.fooddelivery.domain.Payment;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.ScheduledOrder;
import com.fooddelivery.domain.StandardOrder;
import com.fooddelivery.domain.User;
import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class OrderRepository {

    private final Map<String, Order> orders =
            new LinkedHashMap<>();

    private final TextFileStorage storage;
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final DriverRepository driverRepository;

    public OrderRepository() {
        storage = null;
        userRepository = null;
        restaurantRepository = null;
        driverRepository = null;
    }

    public OrderRepository(
            Path filePath,
            UserRepository userRepository,
            RestaurantRepository restaurantRepository,
            DriverRepository driverRepository) {

        if (userRepository == null
                || restaurantRepository == null
                || driverRepository == null) {

            throw new IllegalArgumentException(
                    "User, restaurant and driver repositories are required.");
        }

        this.storage = new TextFileStorage(filePath);
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.driverRepository = driverRepository;

        load();
    }

    public void add(Order order) {
        if (order == null) {
            throw new IllegalArgumentException(
                    "Order is required.");
        }

        if (orders.containsKey(order.getId())) {
            throw new IllegalArgumentException(
                    "Order ID already exists.");
        }

        orders.put(order.getId(), order);

        try {
            save();

        } catch (RuntimeException error) {
            orders.remove(order.getId());
            throw error;
        }
    }

    public Optional<Order> findById(String id) {
        return Optional.ofNullable(orders.get(id));
    }

    public List<Order> findAll() {
        return new ArrayList<>(orders.values());
    }

    public List<Order> findByCustomerUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Customer username is required.");
        }

        List<Order> result = new ArrayList<>();

        for (Order order : orders.values()) {
            if (order.getCustomer().getUsername().equals(username)) {
                result.add(order);
            }
        }

        return result;
    }

    public void save() {
        if (storage == null) {
            return;
        }

        Properties data = new Properties();

        data.setProperty("format.version", "1");
        data.setProperty(
                "order.count",
                Integer.toString(orders.size()));

        int index = 0;

        for (Order order : orders.values()) {
            writeOrder(data, "order." + index + ".", order);
            index++;
        }

        try {
            StringWriter writer = new StringWriter();

            data.store(
                    writer,
                    "Smart Food Delivery - Orders");

            storage.writeLines(
                    writer.toString().lines().toList());

        } catch (IOException error) {
            throw new UncheckedIOException(
                    "Could not prepare order data.",
                    error);
        }
    }

    private void writeOrder(
            Properties data,
            String prefix,
            Order order) {

        data.setProperty(prefix + "id", order.getId());

        data.setProperty(
                prefix + "customer",
                order.getCustomer().getUsername());

        data.setProperty(
                prefix + "restaurant",
                order.getRestaurant().getId());

        data.setProperty(
                prefix + "type",
                order.getOrderType().name());

        data.setProperty(
                prefix + "status",
                order.getStatus().name());

        data.setProperty(
                prefix + "zone",
                order.getDeliveryZone());

        data.setProperty(
                prefix + "address",
                order.getDeliveryAddress());

        data.setProperty(
                prefix + "distance",
                Double.toString(order.getDeliveryDistanceKm()));

        data.setProperty(
                prefix + "subtotal",
                order.getSubtotal().toPlainString());

        data.setProperty(
                prefix + "deliveryFee",
                order.getDeliveryFee().toPlainString());

        data.setProperty(
                prefix + "total",
                order.getTotal().toPlainString());

        data.setProperty(
                prefix + "driver",
                order.getAssignedDriver() == null
                        ? ""
                        : order.getAssignedDriver().getId());

        List<OrderItem> items = order.getItems();

        data.setProperty(
                prefix + "item.count",
                Integer.toString(items.size()));

        for (int index = 0; index < items.size(); index++) {
            OrderItem item = items.get(index);
            String itemPrefix = prefix + "item." + index + ".";

            data.setProperty(
                    itemPrefix + "menuId",
                    item.getMenuItem().getId());

            data.setProperty(
                    itemPrefix + "quantity",
                    Integer.toString(item.getQuantity()));

            data.setProperty(
                    itemPrefix + "unitPrice",
                    item.getUnitPrice().toPlainString());
        }

        if (order instanceof ExpressOrder express) {
            data.setProperty(
                    prefix + "expressFee",
                    express.getExpressFee().toPlainString());
        }

        if (order instanceof ScheduledOrder scheduled) {
            data.setProperty(
                    prefix + "scheduledTime",
                    scheduled.getScheduledDeliveryTime().toString());
        }

        Payment payment = order.getPayment();

        data.setProperty(
                prefix + "payment.present",
                Boolean.toString(payment != null));

        if (payment != null) {
            data.setProperty(
                    prefix + "payment.id",
                    payment.getId());

            data.setProperty(
                    prefix + "payment.amountDue",
                    payment.getAmountDue().toPlainString());

            data.setProperty(
                    prefix + "payment.amountReceived",
                    payment.getAmountReceived().toPlainString());
        }
    }

    private void load() {
        List<String> lines = storage.readLines();

        if (lines.isEmpty()) {
            return;
        }

        Map<Driver, DriverStatus> originalDriverStatuses =
                new LinkedHashMap<>();

        try {
            Properties data = new Properties();

            data.load(new StringReader(
                    String.join("\n", lines)));

            if (!"1".equals(required(data, "format.version"))) {
                throw new IllegalArgumentException(
                        "Unsupported order file version.");
            }

            int count = readCount(data, "order.count");

            List<RestoreEntry> entries = new ArrayList<>();

            Map<String, Order> loadedOrders =
                    new LinkedHashMap<>();

            for (int index = 0; index < count; index++) {
                String prefix = "order." + index + ".";

                Order order = readOrder(data, prefix);

                if (loadedOrders.putIfAbsent(
                        order.getId(), order) != null) {

                    throw new IllegalArgumentException(
                            "Duplicate order ID in file.");
                }

                entries.add(new RestoreEntry(
                        order,
                        OrderStatus.valueOf(
                                required(data, prefix + "status")),
                        requiredValue(data, prefix + "driver"),
                        readPayment(data, prefix, order.getId())));
            }

            for (Driver driver : driverRepository.findAll()) {
                originalDriverStatuses.put(
                        driver, driver.getStatus());

                driver.markAvailable();
            }

            // Restore completed history before active assignments.
            for (RestoreEntry entry : entries) {
                if (isTerminal(entry.status())) {
                    restoreState(entry);
                }
            }

            for (RestoreEntry entry : entries) {
                if (!isTerminal(entry.status())) {
                    restoreState(entry);
                }
            }

            // Preserve any separately recorded busy drivers.
            for (Map.Entry<Driver, DriverStatus> entry
                    : originalDriverStatuses.entrySet()) {

                if (entry.getValue() == DriverStatus.BUSY
                        && entry.getKey().isAvailable()) {

                    entry.getKey().markBusy();
                }
            }

            orders.putAll(loadedOrders);

        } catch (IOException | RuntimeException error) {
            for (Map.Entry<Driver, DriverStatus> entry
                    : originalDriverStatuses.entrySet()) {

                Driver driver = entry.getKey();
                driver.markAvailable();

                if (entry.getValue() == DriverStatus.BUSY) {
                    driver.markBusy();
                }
            }

            throw new IllegalStateException(
                    "Could not load orders. Check the saved data files.",
                    error);
        }
    }

    private Order readOrder(
            Properties data,
            String prefix) {

        String id = required(data, prefix + "id");

        User customer = userRepository.findByUsername(
                required(data, prefix + "customer"))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Saved order customer was not found."));

        Restaurant restaurant = restaurantRepository.findById(
                required(data, prefix + "restaurant"))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Saved order restaurant was not found."));

        List<OrderItem> items = readItems(
                data, prefix, restaurant);

        String zone = required(data, prefix + "zone");
        String address = required(data, prefix + "address");

        double distance = Double.parseDouble(
                required(data, prefix + "distance"));

        BigDecimal subtotal = readMoney(
                data, prefix + "subtotal");

        BigDecimal deliveryFee = readMoney(
                data, prefix + "deliveryFee");

        BigDecimal total = readMoney(
                data, prefix + "total");

        DeliveryFeeStrategy storedDeliveryFee =
                ignoredDistance -> deliveryFee;

        PricingStrategy storedPricing =
                (ignoredSubtotal, ignoredFee) -> total;

        OrderType type = OrderType.valueOf(
                required(data, prefix + "type"));

        Order order;

        switch (type) {
            case STANDARD:
                order = new StandardOrder(
                        id, customer, restaurant, items,
                        zone, address, distance,
                        storedDeliveryFee, storedPricing);
                break;

            case EXPRESS:
                BigDecimal expressFee = readMoney(
                        data, prefix + "expressFee");

                PricingStrategy storedBasePricing =
                        (ignoredSubtotal, ignoredFee) ->
                                total.subtract(expressFee);

                order = new ExpressOrder(
                        id, customer, restaurant, items,
                        zone, address, distance,
                        storedDeliveryFee,
                        expressFee,
                        storedBasePricing);
                break;

            case SCHEDULED:
                LocalDateTime scheduledTime = LocalDateTime.parse(
                        required(data, prefix + "scheduledTime"));

                // Restore an existing order, even after its scheduled date.
                Clock restorationClock = Clock.fixed(
                        scheduledTime.minusNanos(1)
                                .toInstant(ZoneOffset.UTC),
                        ZoneOffset.UTC);

                order = new ScheduledOrder(
                        id, customer, restaurant, items,
                        zone, address, distance,
                        storedDeliveryFee,
                        storedPricing,
                        scheduledTime,
                        restorationClock);
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported saved order type.");
        }

        if (order.getSubtotal().compareTo(subtotal) != 0) {
            throw new IllegalArgumentException(
                    "Saved subtotal does not match order items.");
        }

        return order;
    }

    private List<OrderItem> readItems(
            Properties data,
            String prefix,
            Restaurant restaurant) {

        int count = readCount(data, prefix + "item.count");
        List<OrderItem> items = new ArrayList<>();

        for (int index = 0; index < count; index++) {
            String itemPrefix = prefix + "item." + index + ".";

            String menuId = required(
                    data, itemPrefix + "menuId");

            MenuItem menuItem = restaurant.getMenu().stream()
                    .filter(item -> menuId.equals(item.getId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Saved menu item was not found: " + menuId));

            int quantity = Integer.parseInt(
                    required(data, itemPrefix + "quantity"));

            OrderItem item = new OrderItem(menuItem, quantity);

            BigDecimal savedUnitPrice = readMoney(
                    data, itemPrefix + "unitPrice");

            if (item.getUnitPrice().compareTo(savedUnitPrice) != 0) {
                throw new IllegalArgumentException(
                        "Menu price differs from the saved order price.");
            }

            items.add(item);
        }

        return items;
    }

    private Payment readPayment(
            Properties data,
            String prefix,
            String orderId) {

        String present = required(
                data, prefix + "payment.present");

        if ("false".equals(present)) {
            return null;
        }

        if (!"true".equals(present)) {
            throw new IllegalArgumentException(
                    "Invalid saved payment flag.");
        }

        return new Payment(
                required(data, prefix + "payment.id"),
                orderId,
                readMoney(data, prefix + "payment.amountDue"),
                readMoney(data, prefix + "payment.amountReceived"));
    }

    private void restoreState(RestoreEntry entry) {
        Order order = entry.order();
        OrderStatus target = entry.status();

        if ((target == OrderStatus.OUT_FOR_DELIVERY
                || target == OrderStatus.DELIVERED)
                && entry.driverId().isBlank()) {

            throw new IllegalArgumentException(
                    "A delivery order must have an assigned driver.");
        }

        if (!entry.driverId().isBlank()) {
            Driver driver = driverRepository.findById(
                    entry.driverId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Saved order driver was not found."));

            order.assignDriver(driver);
        }

        if (entry.payment() != null) {
            order.recordPayment(entry.payment());
        }

        if (target == OrderStatus.CANCELLED) {
            order.setStatus(OrderStatus.CANCELLED);
            return;
        }

        if (target == OrderStatus.PENDING) {
            return;
        }

        OrderStatus[] lifecycle = {
                OrderStatus.CONFIRMED,
                OrderStatus.PREPARING,
                OrderStatus.READY,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED
        };

        for (OrderStatus status : lifecycle) {
            order.setStatus(status);

            if (status == target) {
                return;
            }
        }

        throw new IllegalArgumentException(
                "Unsupported saved order status.");
    }

    private boolean isTerminal(OrderStatus status) {
        return status == OrderStatus.DELIVERED
                || status == OrderStatus.CANCELLED;
    }

    private int readCount(
            Properties data,
            String key) {

        int count = Integer.parseInt(required(data, key));

        if (count < 0) {
            throw new IllegalArgumentException(
                    "Count must not be negative: " + key);
        }

        return count;
    }

    private BigDecimal readMoney(
            Properties data,
            String key) {

        BigDecimal amount = new BigDecimal(required(data, key));

        if (amount.signum() < 0) {
            throw new IllegalArgumentException(
                    "Saved amount must not be negative: " + key);
        }

        return amount;
    }

    private String required(
            Properties data,
            String key) {

        String value = requiredValue(data, key);

        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    "Empty order property: " + key);
        }

        return value;
    }

    private String requiredValue(
            Properties data,
            String key) {

        String value = data.getProperty(key);

        if (value == null) {
            throw new IllegalArgumentException(
                    "Missing order property: " + key);
        }

        return value;
    }

    private record RestoreEntry(
            Order order,
            OrderStatus status,
            String driverId,
            Payment payment) {
    }
}