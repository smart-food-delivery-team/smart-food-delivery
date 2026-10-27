package com.fooddelivery.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

public class PaymentTest {

    private Payment createPayment(String due, String received) {
        return new Payment(
                "p1",
                "o1",
                new BigDecimal(due),
                new BigDecimal(received));
    }

    @Test
    void exactPaymentHasNoChange() {
        Payment payment = createPayment("21.00", "21.00");

        assertEquals("p1", payment.getId());
        assertEquals("o1", payment.getOrderId());
        assertEquals(PaymentStatus.PAID, payment.getStatus());

        assertEquals(
                new BigDecimal("21.00"),
                payment.getAmountDue());

        assertEquals(
                new BigDecimal("21.00"),
                payment.getAmountReceived());

        assertEquals(
                new BigDecimal("0.00"),
                payment.getChange());
    }

    @Test
    void extraCashProducesCorrectChange() {
        Payment payment = createPayment("21.00", "25.00");

        assertEquals(
                new BigDecimal("4.00"),
                payment.getChange());
    }

    @Test
    void decimalChangeIsCalculatedExactly() {
        Payment payment = createPayment("10.10", "20.00");

        assertEquals(
                new BigDecimal("9.90"),
                payment.getChange());
    }

    @Test
    void amountsAreNormalizedToTwoDecimalPlaces() {
        Payment payment = createPayment("21", "25.0");

        assertEquals(
                new BigDecimal("21.00"),
                payment.getAmountDue());

        assertEquals(
                new BigDecimal("25.00"),
                payment.getAmountReceived());
    }

    @Test
    void insufficientCashIsRejected() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> createPayment("21.00", "20.99"));

        assertEquals(
                "Received amount is less than the amount due.",
                error.getMessage());
    }

    @Test
    void negativeReceivedAmountIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createPayment("21.00", "-5.00"));
    }

    @Test
    void zeroAmountDueIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createPayment("0.00", "10.00"));
    }

    @Test
    void negativeAmountDueIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createPayment("-5.00", "10.00"));
    }

    @Test
    void nullAmountDueIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Payment(
                        "p1",
                        "o1",
                        null,
                        new BigDecimal("25.00")));
    }

    @Test
    void nullReceivedAmountIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Payment(
                        "p1",
                        "o1",
                        new BigDecimal("21.00"),
                        null));
    }

    @Test
    void fractionalCentInAmountDueIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createPayment("21.001", "25.00"));
    }

    @Test
    void fractionalCentInReceivedAmountIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> createPayment("21.00", "25.001"));
    }
}