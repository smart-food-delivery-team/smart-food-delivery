package com.fooddelivery.persistence;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.fooddelivery.domain.BicycleDriver;
import com.fooddelivery.domain.CarDriver;
import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.DriverStatus;
import com.fooddelivery.domain.ElectricVehicleDriver;
import com.fooddelivery.domain.ExpressOrder;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.MotorcycleDriver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.OrderType;
import com.fooddelivery.domain.Payment;
import com.fooddelivery.domain.PaymentStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.ScheduledOrder;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.service.CashPaymentService;
import com.fooddelivery.service.DriverAssignmentService;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.strategy.NearestDriverStrategy;

public class FilePersistenceTest {

    @TempDir
    Path directory;

    private UserRepository users;
    private RestaurantRepository restaurants;
    private DriverRepository drivers;
    private OrderRepository orders;

    private OrderService orderService;
    private DriverAssignmentService assignmentService;

    private User customer;
    private MenuItem pizza;
    private Clock clock;

    @BeforeEach
    void setUp() {
        users = new UserRepository(
                directory.resolve("users.txt"));

        customer = new User(
                "customer1",
                "customer123",
                UserRole.CUSTOMER);

        users.add(customer);

        restaurants = new RestaurantRepository(
                directory.resolve("restaurants.txt"));

        Restaurant restaurant = new Restaurant(
                "r1", "مطعم البيتزا", true, 0, 0);

        pizza = new MenuItem(
                "m1", "بيتزا", 10.5, true);

        restaurant.addMenuItem(pizza);
        restaurants.add(restaurant);

        drivers = new DriverRepository(
                directory.resolve("drivers.txt"));

        drivers.add(new BicycleDriver(
                "d1", "Ahmad",
                2, 0, 15, 5, 6));

        orders = new OrderRepository(
                directory.resolve("orders.txt"),
                users,
                restaurants,
                drivers);

        clock = Clock.fixed(
                Instant.parse("2026-11-05T19:00:00Z"),
                ZoneOffset.UTC);

        configureServices();
    }

    private void configureServices() {
        NotificationManager notifications =
                new NotificationManager();

        orderService = new OrderService(
                orders,
                restaurants,
                notifications,
                clock,
                drivers);

        assignmentService = new DriverAssignmentService(
                drivers,
                orders,
                notifications);
    }

    private void reloadRepositories() {
        users = new UserRepository(
                directory.resolve("users.txt"));

        restaurants = new RestaurantRepository(
                directory.resolve("restaurants.txt"));

        drivers = new DriverRepository(
                directory.resolve("drivers.txt"));

        orders = new OrderRepository(
                directory.resolve("orders.txt"),
                users,
                restaurants,
                drivers);

        configureServices();
    }

    private Order createStandardOrder() {
        return orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 3)),
                "Downtown",
                "شارع الجامعة، بناية 12");
    }

    private void preparePaidDelivery(Order order) {
        assignmentService.assignDriver(
                order.getId(),
                new NearestDriverStrategy());

        orderService.confirmOrder(order);
        orderService.startPreparing(order);

        orderService.updateOrderStatus(
                order, OrderStatus.READY);

        orderService.updateOrderStatus(
                order, OrderStatus.OUT_FOR_DELIVERY);

        new CashPaymentService(orders).pay(
                order.getId(),
                order.getTotal().add(new BigDecimal("1.00")));
    }

    private void assertMoney(
            String expected,
            BigDecimal actual) {

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void savedUserCanLogInAfterReload() {
        UserRepository reloaded = new UserRepository(
                directory.resolve("users.txt"));

        User saved = reloaded.findByUsername("customer1")
                .orElseThrow();

        assertEquals(UserRole.CUSTOMER, saved.getRole());
        assertTrue(saved.matchesPassword("customer123"));
        assertFalse(saved.matchesPassword("wrong-password"));

        assertEquals(
                customer.getPasswordSaltBase64(),
                saved.getPasswordSaltBase64());

        assertEquals(
                customer.getPasswordHashBase64(),
                saved.getPasswordHashBase64());
    }

    @Test
    void restaurantAndArabicMenuAreRestored() {
        RestaurantRepository reloaded =
                new RestaurantRepository(
                        directory.resolve("restaurants.txt"));

        Restaurant saved = reloaded.findById("r1")
                .orElseThrow();

        assertEquals("مطعم البيتزا", saved.getName());
        assertTrue(saved.isOpen());
        assertTrue(saved.isZoneAllowed("Downtown"));
        assertEquals(15.0, saved.getMinOrderAmount());

        assertEquals(1, saved.getMenu().size());

        MenuItem savedItem = saved.getMenu().get(0);

        assertEquals("m1", savedItem.getId());
        assertEquals("بيتزا", savedItem.getName());
        assertEquals(10.5, savedItem.getPrice());
        assertTrue(savedItem.isAvailable());
    }

    @Test
    void driverTypesLimitsAndBusyStatusAreRestored() {
        drivers.add(new MotorcycleDriver(
                "d2", "Omar",
                4, 0, 40, 15, 12));

        drivers.add(new CarDriver(
                "d3", "Ali",
                8, 0, 50, 50, 40));

        drivers.add(new ElectricVehicleDriver(
                "d4", "Sami",
                1, 0, 45, 50, 30, 7));

        drivers.findById("d1")
                .orElseThrow()
                .markBusy();

        drivers.save();

        DriverRepository reloaded =
                new DriverRepository(
                        directory.resolve("drivers.txt"));

        Driver bicycle = reloaded.findById("d1")
                .orElseThrow();

        assertInstanceOf(BicycleDriver.class, bicycle);
        assertEquals(DriverStatus.BUSY, bicycle.getStatus());
        assertEquals(5.0, bicycle.getMaxDeliveryDistanceKm());
        assertEquals(6, bicycle.getMaxOrderItems());

        assertInstanceOf(
                MotorcycleDriver.class,
                reloaded.findById("d2").orElseThrow());

        assertInstanceOf(
                CarDriver.class,
                reloaded.findById("d3").orElseThrow());

        ElectricVehicleDriver electric = assertInstanceOf(
                ElectricVehicleDriver.class,
                reloaded.findById("d4").orElseThrow());

        assertEquals(7.0, electric.getRemainingRangeKm());
        assertEquals(4, reloaded.findAll().size());
    }

    @Test
    void activeOrderRestoresPricePaymentAndAssignedDriver() {
        Order order = createStandardOrder();

        preparePaidDelivery(order);

        String orderId = order.getId();
        String paymentId = order.getPayment().getId();

        reloadRepositories();

        Order saved = orders.findById(orderId).orElseThrow();

        assertEquals(OrderType.STANDARD, saved.getOrderType());
        assertEquals(
                OrderStatus.OUT_FOR_DELIVERY,
                saved.getStatus());

        assertEquals(
                "شارع الجامعة، بناية 12",
                saved.getDeliveryAddress());

        assertMoney("31.50", saved.getSubtotal());
        assertMoney("5.00", saved.getDeliveryFee());
        assertMoney("36.50", saved.getTotal());

        assertEquals(3, saved.getItems().get(0).getQuantity());

        assertSame(
                users.findByUsername("customer1").orElseThrow(),
                saved.getCustomer());

        assertSame(
                restaurants.findById("r1").orElseThrow(),
                saved.getRestaurant());

        assertSame(
                saved.getRestaurant().getMenu().get(0),
                saved.getItems().get(0).getMenuItem());

        Payment payment = saved.getPayment();

        assertNotNull(payment);
        assertEquals(paymentId, payment.getId());
        assertEquals(PaymentStatus.PAID, saved.getPaymentStatus());
        assertMoney("36.50", payment.getAmountDue());
        assertMoney("1.00", payment.getChange());

        assertSame(
                drivers.findById("d1").orElseThrow(),
                saved.getAssignedDriver());

        assertFalse(saved.getAssignedDriver().isAvailable());
    }

    @Test
    void deliveredHistoryAndNewAssignmentCanShareSameDriver() {
        Order completed = createStandardOrder();

        preparePaidDelivery(completed);

        orderService.updateOrderStatus(
                completed, OrderStatus.DELIVERED);

        assertTrue(
                drivers.findById("d1")
                        .orElseThrow()
                        .isAvailable());

        Order active = createStandardOrder();

        assignmentService.assignDriver(
                active.getId(),
                new NearestDriverStrategy());

        String completedId = completed.getId();
        String activeId = active.getId();

        reloadRepositories();

        Order savedCompleted =
                orders.findById(completedId).orElseThrow();

        Order savedActive =
                orders.findById(activeId).orElseThrow();

        Driver savedDriver =
                drivers.findById("d1").orElseThrow();

        assertEquals(
                OrderStatus.DELIVERED,
                savedCompleted.getStatus());

        assertEquals(
                PaymentStatus.PAID,
                savedCompleted.getPaymentStatus());

        assertEquals(
                OrderStatus.PENDING,
                savedActive.getStatus());

        assertSame(savedDriver, savedCompleted.getAssignedDriver());
        assertSame(savedDriver, savedActive.getAssignedDriver());

        assertFalse(savedDriver.isAvailable());
    }

    @Test
    void expressOrderRestoresOriginalTotalAndExpressFee() {
        Order order = orderService.placeExpressOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 3)),
                "Downtown",
                "Main Street",
                new BigDecimal("3.00"));

        String id = order.getId();

        reloadRepositories();

        ExpressOrder saved = assertInstanceOf(
                ExpressOrder.class,
                orders.findById(id).orElseThrow());

        assertMoney("3.00", saved.getExpressFee());
        assertMoney("39.50", saved.getTotal());
    }

    @Test
    void scheduledOrderCanReloadAfterItsScheduledDate() {
        clock = Clock.fixed(
                Instant.parse("2020-01-01T10:00:00Z"),
                ZoneOffset.UTC);

        configureServices();

        LocalDateTime deliveryTime =
                LocalDateTime.now(clock).plusHours(2);

        Order order = orderService.placeScheduledOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 2)),
                "Downtown",
                "Main Street",
                deliveryTime);

        String id = order.getId();

        reloadRepositories();

        ScheduledOrder saved = assertInstanceOf(
                ScheduledOrder.class,
                orders.findById(id).orElseThrow());

        assertEquals(
                deliveryTime,
                saved.getScheduledDeliveryTime());

        assertMoney("26.00", saved.getTotal());
    }
}