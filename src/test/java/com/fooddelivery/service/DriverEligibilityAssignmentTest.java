package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.BicycleDriver;
import com.fooddelivery.domain.CarDriver;
import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.ElectricVehicleDriver;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.MotorcycleDriver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.DriverRepository;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.FastestDriverStrategy;
import com.fooddelivery.strategy.NearestDriverStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class DriverEligibilityAssignmentTest {

    private DriverRepository driverRepository;
    private OrderRepository orderRepository;
    private DriverAssignmentService assignmentService;

    private User customer;
    private Restaurant restaurant;
    private MenuItem pizza;

    @BeforeEach
    void setUp() {
        driverRepository = new DriverRepository();
        orderRepository = new OrderRepository();

        assignmentService = new DriverAssignmentService(
                driverRepository,
                orderRepository,
                new NotificationManager());

        customer = new User(
                "customer1", "customer123", UserRole.CUSTOMER);

        restaurant = new Restaurant(
                "r1", "Pizza Palace", true, 0, 0);

        pizza = new MenuItem("m1", "Pizza", 10.5, true);
        restaurant.addMenuItem(pizza);
    }

    private Order createOrder(
            double distanceKm,
            List<OrderItem> items) {

        Order order = new Order(
                "o1",
                customer,
                restaurant,
                items,
                "Downtown",
                "Main Street, Building 12",
                distanceKm,
                new DistanceBasedDeliveryFeeStrategy(),
                new PricingStrategy.RegularPricingStrategy());

        orderRepository.add(order);

        return order;
    }

    @Test
    void nearestBicycleIsSkippedWhenDeliveryIsTooFar() {
        Driver bicycle = new BicycleDriver(
                "b1", "Ahmad", 1, 0, 15, 5, 6);

        Driver motorcycle = new MotorcycleDriver(
                "m1", "Omar", 4, 0, 40, 15, 12);

        driverRepository.add(bicycle);
        driverRepository.add(motorcycle);

        Order order = createOrder(
                10, List.of(new OrderItem(pizza, 2)));

        Driver selected = assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        assertSame(motorcycle, selected);
        assertSame(motorcycle, order.getAssignedDriver());

        assertTrue(bicycle.isAvailable());
        assertFalse(motorcycle.isAvailable());
    }

    @Test
    void carIsSelectedWhenOrderExceedsBicycleCapacity() {
        Driver bicycle = new BicycleDriver(
                "b1", "Ahmad", 1, 0, 15, 5, 6);

        Driver car = new CarDriver(
                "c1", "Ali", 5, 0, 50, 50, 40);

        driverRepository.add(bicycle);
        driverRepository.add(car);

        Order order = createOrder(
                2, List.of(new OrderItem(pizza, 10)));

        Driver selected = assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        assertSame(car, selected);
        assertTrue(bicycle.isAvailable());
        assertFalse(car.isAvailable());
    }

    @Test
    void fastestElectricVehicleIsSkippedWhenBatteryIsInsufficient() {
        Driver electricVehicle = new ElectricVehicleDriver(
                "e1", "Sami", 1, 0, 60, 50, 30, 3);

        Driver car = new CarDriver(
                "c1", "Ali", 5, 0, 40, 50, 40);

        driverRepository.add(electricVehicle);
        driverRepository.add(car);

        Order order = createOrder(
                8, List.of(new OrderItem(pizza, 2)));

        Driver selected = assignmentService.assignDriver(
                order.getId(), new FastestDriverStrategy());

        assertSame(car, selected);
        assertTrue(electricVehicle.isAvailable());
        assertFalse(car.isAvailable());
    }

    @Test
    void noEligibleDriversLeavesOrderAndDriversUnchanged() {
        Driver bicycle = new BicycleDriver(
                "b1", "Ahmad", 1, 0, 15, 5, 6);

        Driver electricVehicle = new ElectricVehicleDriver(
                "e1", "Sami", 2, 0, 50, 50, 30, 3);

        driverRepository.add(bicycle);
        driverRepository.add(electricVehicle);

        Order order = createOrder(
                10, List.of(new OrderItem(pizza, 2)));

        assertThrows(
                IllegalStateException.class,
                () -> assignmentService.assignDriver(
                        order.getId(), new NearestDriverStrategy()));

        assertNull(order.getAssignedDriver());
        assertTrue(bicycle.isAvailable());
        assertTrue(electricVehicle.isAvailable());
    }

    @Test
    void capacityUsesSumOfQuantitiesAcrossAllOrderItems() {
        MenuItem fries = new MenuItem(
                "m2", "Fries", 3.0, true);

        restaurant.addMenuItem(fries);

        Driver bicycle = new BicycleDriver(
                "b1", "Ahmad", 1, 0, 15, 5, 6);

        Driver car = new CarDriver(
                "c1", "Ali", 5, 0, 50, 50, 40);

        driverRepository.add(bicycle);
        driverRepository.add(car);

        Order order = createOrder(
                2,
                List.of(
                        new OrderItem(pizza, 4),
                        new OrderItem(fries, 3)));

        assertEquals(7, order.getTotalItemQuantity());
        assertEquals(2.0, order.getDeliveryDistanceKm());

        Driver selected = assignmentService.assignDriver(
                order.getId(), new NearestDriverStrategy());

        assertSame(car, selected);
        assertTrue(bicycle.isAvailable());
    }

    @Test
    void orderRejectsDirectAssignmentOfIneligibleDriver() {
        Driver bicycle = new BicycleDriver(
                "b1", "Ahmad", 1, 0, 15, 5, 6);

        Order order = createOrder(
                10, List.of(new OrderItem(pizza, 2)));

        assertThrows(
                IllegalStateException.class,
                () -> order.assignDriver(bicycle));

        assertNull(order.getAssignedDriver());
        assertTrue(bicycle.isAvailable());
    }
}