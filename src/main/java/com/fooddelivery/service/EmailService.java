package com.fooddelivery.service;

public interface EmailService {

    void sendEmail(
            String recipient,
            String subject,
            String body);
}