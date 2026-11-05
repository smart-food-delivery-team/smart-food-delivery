package com.fooddelivery.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class OrderTypeTest {

    private User customer;
    private Restaurant restaurant;
    private List<OrderItem> items;

    private Clock clock;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        customer = new User(
                "customer1", "customer123", UserRole.CUSTOMER);

        restaurant = new Restaurant(
                "r1", "Pizza Palace", true);

        MenuItem pizza = new MenuItem(
                "m1", "Pizza", 10.5, true);

        restaurant.addMenuItem(pizza);

        items = List.of(new OrderItem(pizza, 2));

        clock = Clock.fixed(
                Instant.parse("2026-11-05T10:00:00Z"),
                ZoneOffset.UTC);

        now = LocalDateTime.now(clock);
    }

    private void assertAmount(String expected, BigDecimal actual) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual));
    }

    private ScheduledOrder createScheduledOrder(
            LocalDateTime deliveryTime) {

        return new ScheduledOrder(
                "o1",
                customer,
                restaurant,
                items,
                "Downtown",
                "Main Street, Building 12",
                2.0,
                new DistanceBasedDeliveryFeeStrategy(),
                new PricingStrategy.RegularPricingStrategy(),
                deliveryTime,
                clock);
    }

    @Test
    void standardOrderUsesRegularPricing() {
        Order order = new StandardOrder(
                "o1",
                customer,
                restaurant,
                items,
                "Downtown",
                "Main Street, Building 12");

        assertEquals(OrderType.STANDARD, order.getOrderType());
        assertEquals(OrderStatus.PENDING, order.getStatus());

        assertAmount("21.00", order.getSubtotal());
        assertAmount("5.00", order.getDeliveryFee());
        assertAmount("26.00", order.getTotal());
    }

    @Test
    void expressOrderAddsExpressFeeExactlyOnce() {
        ExpressOrder order = new ExpressOrder(
                "o1",
                customer,
                restaurant,
                items,
                "Downtown",
                "Main Street, Building 12",
                new BigDecimal("3.00"));

        assertEquals(OrderType.EXPRESS, order.getOrderType());

        assertAmount("21.00", order.getSubtotal());
        assertAmount("5.00", order.getDeliveryFee());
        assertAmount("3.00", order.getExpressFee());
        assertAmount("29.00", order.getTotal());
    }

    @Test
    void expressOrderUsesSuppliedDeliveryDistance() {
        Order order = new ExpressOrder(
                "o1",
                customer,
                restaurant,
                items,
                "Downtown",
                "Main Street, Building 12",
                5.0,
                new DistanceBasedDeliveryFeeStrategy(),
                new BigDecimal("3.00"));

        assertEquals(5.0, order.getDeliveryDistanceKm());
        assertAmount("10.00", order.getDeliveryFee());
        assertAmount("34.00", order.getTotal());
    }

    @Test
    void zeroExpressFeeIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ExpressOrder(
                        "o1",
                        customer,
                        restaurant,
                        items,
                        "Downtown",
                        "Main Street, Building 12",
                        BigDecimal.ZERO));
    }

    @Test
    void negativeExpressFeeIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ExpressOrder(
                        "o1",
                        customer,
                        restaurant,
                        items,
                        "Downtown",
                        "Main Street, Building 12",
                        new BigDecimal("-3.00")));
    }

    @Test
    void fractionalCentExpressFeeIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ExpressOrder(
                        "o1",
                        customer,
                        restaurant,
                        items,
                        "Downtown",
                        "Main Street, Building 12",
                        new BigDecimal("3.001")));
    }

    @Test
    void futureScheduledOrderIsAccepted() {
        LocalDateTime deliveryTime = now.plusHours(2);

        ScheduledOrder order = createScheduledOrder(deliveryTime);

        assertEquals(OrderType.SCHEDULED, order.getOrderType());
        assertEquals(
                deliveryTime, order.getScheduledDeliveryTime());

        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertAmount("26.00", order.getTotal());
    }

    @Test
    void pastScheduledTimeIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createScheduledOrder(now.minusMinutes(1)));
    }

    @Test
    void scheduledTimeEqualToNowIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createScheduledOrder(now));
    }

    @Test
    void missingScheduledTimeIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createScheduledOrder(null));
    }

    @Test
    void orderReferenceUsesActualSubtype() {
        Order standard = new StandardOrder(
                "o1",
                customer,
                restaurant,
                items,
                "Downtown",
                "Main Street, Building 12");

        Order express = new ExpressOrder(
                "o2",
                customer,
                restaurant,
                items,
                "Downtown",
                "Main Street, Building 12",
                new BigDecimal("3.00"));

        Order scheduled = createScheduledOrder(now.plusHours(1));

        assertEquals(OrderType.STANDARD, standard.getOrderType());
        assertEquals(OrderType.EXPRESS, express.getOrderType());
        assertEquals(OrderType.SCHEDULED, scheduled.getOrderType());
    }

    @Test
    void scheduledOrderRequiresClock() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ScheduledOrder(
                        "o1",
                        customer,
                        restaurant,
                        items,
                        "Downtown",
                        "Main Street, Building 12",
                        2.0,
                        new DistanceBasedDeliveryFeeStrategy(),
                        new PricingStrategy.RegularPricingStrategy(),
                        now.plusHours(1),
                        null));
    }
}