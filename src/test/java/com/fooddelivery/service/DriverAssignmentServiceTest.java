package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.DriverStatus;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.DriverRepository;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.strategy.FastestDriverStrategy;
import com.fooddelivery.strategy.NearestDriverStrategy;

public class DriverAssignmentServiceTest {

    private DriverRepository driverRepository;
    private OrderRepository orderRepository;
    private DriverAssignmentService assignmentService;

    private Restaurant restaurant;
    private User customer;
    private MenuItem pizza;
    private Order order;

    private Driver nearDriver;
    private Driver fastDriver;

    @BeforeEach
    void setUp() {
        driverRepository = new DriverRepository();
        orderRepository = new OrderRepository();

        assignmentService = new DriverAssignmentService(
                driverRepository,
                orderRepository,
                new NotificationManager());

        restaurant = new Restaurant(
                "r1", "Pizza Palace", true, 0, 0);

        pizza = new MenuItem("m1", "Pizza", 10.5, true);
        restaurant.addMenuItem(pizza);

        customer = new User(
                "customer1", "customer123", UserRole.CUSTOMER);

        order = createOrder("o1");
        orderRepository.add(order);

        nearDriver = new Driver(
                "d1", "Near Driver", 2, 0, 10);

        fastDriver = new Driver(
                "d2", "Fast Driver", 4, 0, 40);

        driverRepository.add(nearDriver);
        driverRepository.add(fastDriver);
    }

    private Order createOrder(String id) {
        return new Order(
                id,
                customer,
                restaurant,
                List.of(new OrderItem(pizza, 2)),
                "Downtown",
                "Main Street, Building 12");
    }

    @Test
    void nearestDriverIsAssignedAndBecomesBusy() {
        Driver selected = assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        assertSame(nearDriver, selected);
        assertSame(nearDriver, order.getAssignedDriver());
        assertEquals(DriverStatus.BUSY, nearDriver.getStatus());
        assertTrue(fastDriver.isAvailable());

        assertSame(
                nearDriver,
                orderRepository.findById(order.getId())
                        .orElseThrow()
                        .getAssignedDriver());
    }

    @Test
    void fastestStrategyAssignsFastestArrival() {
        Driver selected = assignmentService.assignDriver(
                order.getId(), new FastestDriverStrategy());

        assertSame(fastDriver, selected);
        assertSame(fastDriver, order.getAssignedDriver());
        assertFalse(fastDriver.isAvailable());
        assertTrue(nearDriver.isAvailable());
    }

    @Test
    void busyDriverIsNotAssigned() {
        nearDriver.markBusy();

        Driver selected = assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        assertSame(fastDriver, selected);
        assertSame(fastDriver, order.getAssignedDriver());
    }

    @Test
    void noAvailableDriversRejectsAssignment() {
        nearDriver.markBusy();
        fastDriver.markBusy();

        assertThrows(
                IllegalStateException.class,
                () -> assignmentService.assignDriver(
                        order.getId(),
                        new NearestDriverStrategy()));

        assertNull(order.getAssignedDriver());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertFalse(nearDriver.isAvailable());
        assertFalse(fastDriver.isAvailable());
    }

    @Test
    void unknownOrderDoesNotChangeDrivers() {
        assertThrows(
                IllegalArgumentException.class,
                () -> assignmentService.assignDriver(
                        "unknown", new NearestDriverStrategy()));

        assertTrue(nearDriver.isAvailable());
        assertTrue(fastDriver.isAvailable());
        assertNull(order.getAssignedDriver());
    }

    @Test
    void orderCannotReceiveSecondDriver() {
        assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        assertThrows(
                IllegalStateException.class,
                () -> assignmentService.assignDriver(
                        order.getId(),
                        new FastestDriverStrategy()));

        assertSame(nearDriver, order.getAssignedDriver());
        assertFalse(nearDriver.isAvailable());
        assertTrue(fastDriver.isAvailable());
    }

    @Test
    void busyDriverCannotBeAssignedToAnotherOrder() {
        assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        Order secondOrder = createOrder("o2");
        orderRepository.add(secondOrder);

        Driver selected = assignmentService.assignDriver(
                secondOrder.getId(),
                new NearestDriverStrategy());

        assertSame(fastDriver, selected);
        assertSame(nearDriver, order.getAssignedDriver());
        assertSame(fastDriver, secondOrder.getAssignedDriver());
    }

    @Test
    void cancelledOrderCannotReceiveDriver() {
        order.setStatus(OrderStatus.CANCELLED);

        assertThrows(
                IllegalStateException.class,
                () -> assignmentService.assignDriver(
                        order.getId(),
                        new NearestDriverStrategy()));

        assertNull(order.getAssignedDriver());
        assertTrue(nearDriver.isAvailable());
        assertTrue(fastDriver.isAvailable());
    }

    @Test
    void cancellingOrderReleasesAssignedDriver() {
        assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        order.setStatus(OrderStatus.CANCELLED);

        assertTrue(nearDriver.isAvailable());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertSame(nearDriver, order.getAssignedDriver());
    }

    @Test
    void deliveringOrderReleasesAssignedDriver() {
        assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        order.setStatus(OrderStatus.CONFIRMED);
        order.setStatus(OrderStatus.PREPARING);
        order.setStatus(OrderStatus.READY);
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);

        CashPaymentService paymentService =
                new CashPaymentService(orderRepository);

        paymentService.pay(
                order.getId(), order.getTotal());

        order.setStatus(OrderStatus.DELIVERED);

        assertTrue(nearDriver.isAvailable());
        assertSame(nearDriver, order.getAssignedDriver());
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    @Test
    void strategyCannotReturnDriverOutsideEligibleList() {
        Driver outsider = new Driver(
                "d3", "Outside Driver", 0, 0, 50);

        assertThrows(
                IllegalStateException.class,
                () -> assignmentService.assignDriver(
                        order.getId(),
                        (drivers, x, y) -> outsider));

        assertNull(order.getAssignedDriver());
        assertTrue(outsider.isAvailable());
        assertTrue(nearDriver.isAvailable());
        assertTrue(fastDriver.isAvailable());
    }

    @Test
    void missingStrategyIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> assignmentService.assignDriver(
                        order.getId(), null));

        assertNull(order.getAssignedDriver());
        assertTrue(nearDriver.isAvailable());
        assertTrue(fastDriver.isAvailable());
    }
}