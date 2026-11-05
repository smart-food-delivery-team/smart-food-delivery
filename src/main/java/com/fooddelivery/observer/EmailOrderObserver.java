package com.fooddelivery.observer;

import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.service.EmailService;

public class EmailOrderObserver implements OrderObserver {

    private final EmailService emailService;
    private final Map<String, String> customerEmails;
    private final Executor executor;

    public EmailOrderObserver(
            EmailService emailService,
            Map<String, String> customerEmails) {

        this(
                emailService,
                customerEmails,
                ForkJoinPool.commonPool());
    }

    public EmailOrderObserver(
            EmailService emailService,
            Map<String, String> customerEmails,
            Executor executor) {

        if (emailService == null
                || customerEmails == null
                || executor == null) {

            throw new IllegalArgumentException(
                    "Email service, customer emails and executor are required.");
        }

        for (Map.Entry<String, String> entry
                : customerEmails.entrySet()) {

            if (entry.getKey() == null
                    || entry.getKey().isBlank()
                    || entry.getValue() == null
                    || entry.getValue().isBlank()) {

                throw new IllegalArgumentException(
                        "Customer usernames and emails must not be blank.");
            }
        }

        this.emailService = emailService;
        this.customerEmails = Map.copyOf(customerEmails);
        this.executor = executor;
    }

    @Override
    public void onOrderStatusChanged(
            Order order,
            OrderStatus newStatus) {

        String subject =
                "Order " + order.getId() + ": " + newStatus;

        String body =
                orderDetails(order)
                        + "\nNew status: " + newStatus
                        + "\n\nThank you for using Smart Food Delivery.";

        sendNotification(order, subject, body);
    }

    @Override
    public void onDriverAssigned(
            Order order,
            Driver driver) {

        String subject =
                "Driver assigned to order " + order.getId();

        String body =
                orderDetails(order)
                        + "\nAssigned driver: " + driver.getName()
                        + "\n\nYou will be notified when your order "
                        + "is out for delivery.";

        sendNotification(order, subject, body);
    }

    private String orderDetails(Order order) {
        return "Hello " + order.getCustomer().getUsername() + ","
                + "\n\nOrder ID: " + order.getId()
                + "\nRestaurant: " + order.getRestaurant().getName()
                + "\nTotal: " + order.getTotal().toPlainString()
                + "\nDelivery address: " + order.getDeliveryAddress();
    }

    private void sendNotification(
            Order order,
            String subject,
            String body) {

        String username = order.getCustomer().getUsername();
        String recipient = customerEmails.get(username);

        if (recipient == null) {
            return;
        }

        String orderId = order.getId();

        executor.execute(() -> {
            try {
                emailService.sendEmail(
                        recipient,
                        subject,
                        body);

                System.out.println(
                        "[Email] Submitted to mail server"
                                + " | Order: " + orderId);

            } catch (RuntimeException error) {
                System.err.println(
                        "[Email] Notification failed"
                                + " | Order: " + orderId
                                + " | " + error.getMessage());
            }
        });
    }
}