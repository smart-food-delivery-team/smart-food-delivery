package com.fooddelivery.service;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Properties;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class SmtpEmailService implements EmailService {

    private final Session session;
    private final InternetAddress senderAddress;

    public SmtpEmailService(
            String host,
            int port,
            String username,
            String appPassword) {

        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException(
                    "SMTP host is required.");
        }

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException(
                    "SMTP port must be between 1 and 65535.");
        }

        if (appPassword == null || appPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Email app password is required.");
        }

        senderAddress = validateAddress(username);

        Properties properties = new Properties();

        properties.setProperty(
                "mail.smtp.host", host.trim());

        properties.setProperty(
                "mail.smtp.port", Integer.toString(port));

        properties.setProperty(
                "mail.smtp.auth", "true");

        properties.setProperty(
                "mail.smtp.starttls.enable", "true");

        properties.setProperty(
                "mail.smtp.starttls.required", "true");

        properties.setProperty(
                "mail.smtp.ssl.checkserveridentity", "true");

        properties.setProperty(
                "mail.smtp.connectiontimeout", "10000");

        properties.setProperty(
                "mail.smtp.timeout", "10000");

        properties.setProperty(
                "mail.smtp.writetimeout", "10000");

        session = Session.getInstance(
                properties,
                new Authenticator() {
                    @Override
                    protected PasswordAuthentication
                            getPasswordAuthentication() {

                        return new PasswordAuthentication(
                                senderAddress.getAddress(),
                                appPassword);
                    }
                });
    }

    @Override
    public void sendEmail(
            String recipient,
            String subject,
            String body) {

        InternetAddress recipientAddress =
                validateAddress(recipient);

        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException(
                    "Email subject is required.");
        }

        if (subject.contains("\r") || subject.contains("\n")) {
            throw new IllegalArgumentException(
                    "Email subject must be a single line.");
        }

        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException(
                    "Email body is required.");
        }

        try {
            MimeMessage message = new MimeMessage(session);

            message.setFrom(senderAddress);

            message.setRecipient(
                    Message.RecipientType.TO,
                    recipientAddress);

            message.setSubject(
                    subject,
                    StandardCharsets.UTF_8.name());

            message.setText(
                    body,
                    StandardCharsets.UTF_8.name());

            message.setSentDate(new Date());

            Transport.send(message);

        } catch (MessagingException error) {
            throw new IllegalStateException(
                    "Email could not be sent. "
                            + "Check the connection and email settings.",
                    error);
        }
    }

    private static InternetAddress validateAddress(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Email address is required.");
        }

        if (value.contains("\r") || value.contains("\n")) {
            throw new IllegalArgumentException(
                    "Invalid email address.");
        }

        try {
            InternetAddress address =
                    new InternetAddress(value.trim(), true);

            address.validate();

            return address;

        } catch (AddressException error) {
            throw new IllegalArgumentException(
                    "Invalid email address.",
                    error);
        }
    }
}