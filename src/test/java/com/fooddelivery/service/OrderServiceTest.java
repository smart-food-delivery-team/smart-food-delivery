package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;

public class OrderServiceTest {

    private OrderRepository orderRepository;
    private RestaurantRepository restaurantRepository;
    private OrderService orderService;

    private User customer;
    private Restaurant restaurant;
    private MenuItem pizza;

    @BeforeEach
    void setUp() {
        orderRepository = new OrderRepository();
        restaurantRepository = new RestaurantRepository();

        restaurant = new Restaurant(
                "r1", "Pizza Palace", true);

        pizza = new MenuItem("m1", "Pizza", 10.5, true);
        restaurant.addMenuItem(pizza);
        restaurantRepository.add(restaurant);

        customer = new User(
                "customer1",
                "customer123",
                UserRole.CUSTOMER);

        useTime("2026-11-05T10:00:00Z");
    }

    private void useTime(String instant) {
        Clock clock = Clock.fixed(
                Instant.parse(instant),
                ZoneOffset.UTC);

        orderService = new OrderService(
                orderRepository,
                restaurantRepository,
                new NotificationManager(),
                clock);
    }

    private Order placeValidOrder(User owner) {
        return orderService.placeOrder(
                owner,
                "r1",
                List.of(new OrderItem(pizza, 2)),
                "Downtown",
                "Main Street, Building 12");
    }

    private void assertAmount(
            String expected,
            BigDecimal actual) {

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void validOrderIsSavedWithCorrectTotalAndStatus() {
        Order order = placeValidOrder(customer);

        assertFalse(order.getId().isBlank());
        assertEquals(OrderStatus.PENDING, order.getStatus());

        assertAmount("21.00", order.getSubtotal());
        assertAmount("5.00", order.getDeliveryFee());
        assertAmount("26.00", order.getTotal());

        assertSame(
                order,
                orderRepository.findById(order.getId())
                        .orElseThrow());

        assertEquals(1, orderRepository.findAll().size());
    }

    @Test
    void qualifyingOrderReceivesAutomaticDiscount() {
        Order order = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 3)),
                "Downtown",
                "Main Street, Building 12");

        assertAmount("31.50", order.getSubtotal());
        assertAmount("5.00", order.getDeliveryFee());
        assertAmount("31.50", order.getTotal());

        assertSame(
                order,
                orderRepository.findById(order.getId())
                        .orElseThrow());
    }

    @Test
    void peakSurchargeIsAppliedAutomatically() {
        useTime("2026-11-05T19:00:00Z");

        Order order = placeValidOrder(customer);

        assertAmount("21.00", order.getSubtotal());
        assertAmount("5.00", order.getDeliveryFee());
        assertAmount("31.00", order.getTotal());
    }

    @Test
    void automaticDiscountAndPeakSurchargeApplyTogether() {
        useTime("2026-11-05T19:00:00Z");

        Order order = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 3)),
                "Downtown",
                "Main Street, Building 12");

        assertAmount("31.50", order.getSubtotal());
        assertAmount("5.00", order.getDeliveryFee());
        assertAmount("36.50", order.getTotal());
    }

    @Test
    void emptyOrderIsRejectedWithoutSaving() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(),
                        "Downtown",
                        "Main Street, Building 12"));

        assertEquals(
                "Order must contain at least one item.",
                error.getMessage());

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void unknownRestaurantIsRejectedWithoutSaving() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        "unknown",
                        List.of(new OrderItem(pizza, 2)),
                        "Downtown",
                        "Main Street, Building 12"));

        assertEquals("Restaurant not found.", error.getMessage());
        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void blankAddressIsRejectedWithoutSaving() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(new OrderItem(pizza, 2)),
                        "Downtown",
                        "   "));

        assertEquals(
                "Delivery address cannot be empty.",
                error.getMessage());

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void customerOnlyGetsTheirOwnOrders() {
        User otherCustomer = new User(
                "customer2",
                "password123",
                UserRole.CUSTOMER);

        Order firstOrder = placeValidOrder(customer);
        placeValidOrder(otherCustomer);

        List<Order> result =
                orderService.getCustomerOrders(customer);

        assertEquals(1, result.size());
        assertSame(firstOrder, result.get(0));
    }

    @Test
    void customerWithNoOrdersGetsEmptyList() {
        assertTrue(
                orderService.getCustomerOrders(customer).isEmpty());
    }

    @Test
    void managerCannotPlaceOrder() {
        User manager = new User(
                "manager1",
                "manager123",
                UserRole.MANAGER);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> placeValidOrder(manager));

        assertEquals(
                "A customer account is required.",
                error.getMessage());

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void multipleOrdersAreSavedWithDifferentIds() {
        Order first = placeValidOrder(customer);
        Order second = placeValidOrder(customer);

        assertNotEquals(first.getId(), second.getId());
        assertEquals(2, orderRepository.findAll().size());
    }

    @Test
    void addressOutsideDeliveryZoneIsRejected() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(new OrderItem(pizza, 2)),
                        "Outside City",
                        "Main Street, Building 12"));

        assertEquals(
                "Delivery address is out of the restaurant's allowed zones.",
                error.getMessage());

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void orderBelowMinimumIsRejectedEvenWithDeliveryFee() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(new OrderItem(pizza, 1)),
                        "Downtown",
                        "Main Street, Building 12"));

        assertTrue(
                error.getMessage().contains("minimum order amount"));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void orderExactlyAtMinimumIsAccepted() {
        MenuItem item = new MenuItem(
                "m2", "Meal", 7.5, true);

        restaurant.addMenuItem(item);

        Order order = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(item, 2)),
                "Downtown",
                "Main Street, Building 12");

        assertAmount("15.00", order.getSubtotal());
        assertAmount("5.00", order.getDeliveryFee());
        assertAmount("20.00", order.getTotal());

        assertTrue(
                orderRepository.findById(order.getId()).isPresent());
    }

    @Test
    void pendingOrderCanBeCancelled() {
        Order order = placeValidOrder(customer);

        orderService.cancelOrder(order);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());

        assertEquals(
                OrderStatus.CANCELLED,
                orderRepository.findById(order.getId())
                        .orElseThrow()
                        .getStatus());
    }

    @Test
    void preparingOrderCannotBeCancelled() {
        Order order = placeValidOrder(customer);

        orderService.confirmOrder(order);
        orderService.startPreparing(order);

        assertThrows(
                IllegalStateException.class,
                () -> orderService.cancelOrder(order));

        assertEquals(OrderStatus.PREPARING, order.getStatus());
    }

    @Test
    void pendingOrderCannotSkipConfirmation() {
        Order order = placeValidOrder(customer);

        assertThrows(
                IllegalStateException.class,
                () -> orderService.startPreparing(order));

        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    void cancelledOrderCannotBeConfirmed() {
        Order order = placeValidOrder(customer);

        orderService.cancelOrder(order);

        assertThrows(
                IllegalStateException.class,
                () -> orderService.confirmOrder(order));

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void unsavedOrderCannotBeCancelledThroughService() {
        Order unsavedOrder = new Order(
                "unsaved",
                customer,
                restaurant,
                List.of(new OrderItem(pizza, 2)),
                "Downtown",
                "Main Street, Building 12");

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.cancelOrder(unsavedOrder));

        assertEquals(
                OrderStatus.PENDING,
                unsavedOrder.getStatus());
    }

    @Test
    void deliveryZoneAndDetailedAddressAreSavedSeparately() {
        Order order = placeValidOrder(customer);

        assertEquals("Downtown", order.getDeliveryZone());

        assertEquals(
                "Main Street, Building 12",
                order.getDeliveryAddress());

        assertSame(
                order,
                orderRepository.findById(order.getId())
                        .orElseThrow());
    }

    @Test
    void missingZoneIsRejectedWithoutSaving() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(new OrderItem(pizza, 2)),
                        null,
                        "Main Street, Building 12"));

        assertEquals(
                "Delivery zone is required.",
                error.getMessage());

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void blankZoneIsRejectedWithoutSaving() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(new OrderItem(pizza, 2)),
                        "   ",
                        "Main Street, Building 12"));

        assertEquals(
                "Delivery zone is required.",
                error.getMessage());

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void nullDetailedAddressIsRejectedWithoutSaving() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(new OrderItem(pizza, 2)),
                        "Downtown",
                        null));

        assertEquals(
                "Delivery address cannot be empty.",
                error.getMessage());

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void zoneAndAddressAreTrimmedBeforeSaving() {
        Order order = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 2)),
                "  Downtown  ",
                "  Main Street, Building 12  ");

        assertEquals("Downtown", order.getDeliveryZone());

        assertEquals(
                "Main Street, Building 12",
                order.getDeliveryAddress());
    }
}