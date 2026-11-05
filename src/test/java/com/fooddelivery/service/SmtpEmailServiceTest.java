package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class SmtpEmailServiceTest {

    private SmtpEmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new SmtpEmailService(
                "smtp.example.com",
                587,
                "sender@example.com",
                "test-app-password");
    }

    @Test
    void validEmailContainsCorrectSenderRecipientAndContent()
            throws Exception {

        try (MockedStatic<Transport> transport =
                mockStatic(Transport.class)) {

            emailService.sendEmail(
                    "customer@example.com",
                    "تحديث حالة الطلب",
                    "طلبك أصبح جاهزًا للتوصيل.");

            ArgumentCaptor<Message> capturedMessage =
                    ArgumentCaptor.forClass(Message.class);

            transport.verify(
                    () -> Transport.send(capturedMessage.capture()));

            MimeMessage message = assertInstanceOf(
                    MimeMessage.class,
                    capturedMessage.getValue());

            InternetAddress sender =
                    (InternetAddress) message.getFrom()[0];

            InternetAddress recipient =
                    (InternetAddress) message.getRecipients(
                            Message.RecipientType.TO)[0];

            assertEquals(
                    "sender@example.com",
                    sender.getAddress());

            assertEquals(
                    "customer@example.com",
                    recipient.getAddress());

            assertEquals(1, message.getAllRecipients().length);

            assertEquals(
                    "تحديث حالة الطلب",
                    message.getSubject());

            assertEquals(
                    "طلبك أصبح جاهزًا للتوصيل.",
                    message.getContent());

            assertNotNull(message.getSentDate());

            transport.verifyNoMoreInteractions();
        }
    }

    @Test
    void transportFailureIsReportedWithOriginalCause() {
        try (MockedStatic<Transport> transport =
                mockStatic(Transport.class)) {

            MessagingException cause =
                    new MessagingException(
                            "Simulated mail server failure.");

            transport.when(
                    () -> Transport.send(any(Message.class)))
                    .thenThrow(cause);

            IllegalStateException error = assertThrows(
                    IllegalStateException.class,
                    () -> emailService.sendEmail(
                            "customer@example.com",
                            "Order update",
                            "Your order is ready."));

            assertSame(cause, error.getCause());

            transport.verify(
                    () -> Transport.send(any(Message.class)));
        }
    }

    @Test
    void missingHostIsRejected() {
        for (String host : new String[] {null, "", "   "}) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new SmtpEmailService(
                            host,
                            587,
                            "sender@example.com",
                            "test-app-password"));
        }
    }

    @Test
    void invalidPortIsRejected() {
        for (int port : new int[] {-1, 0, 65536}) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new SmtpEmailService(
                            "smtp.example.com",
                            port,
                            "sender@example.com",
                            "test-app-password"));
        }
    }

    @Test
    void invalidSenderIsRejected() {
        String[] invalidSenders = {
                null,
                "",
                "   ",
                "invalid-address",
                "sender@example.com\r\nBcc: other@example.com"
        };

        for (String sender : invalidSenders) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new SmtpEmailService(
                            "smtp.example.com",
                            587,
                            sender,
                            "test-app-password"));
        }
    }

    @Test
    void missingAppPasswordIsRejected() {
        for (String password : new String[] {null, "", "   "}) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new SmtpEmailService(
                            "smtp.example.com",
                            587,
                            "sender@example.com",
                            password));
        }
    }

    @Test
    void invalidRecipientIsRejectedBeforeTransport() {
        try (MockedStatic<Transport> transport =
                mockStatic(Transport.class)) {

            String[] invalidRecipients = {
                    null,
                    "",
                    "   ",
                    "invalid-address",
                    "customer@example.com\nBcc: other@example.com"
            };

            for (String recipient : invalidRecipients) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> emailService.sendEmail(
                                recipient,
                                "Order update",
                                "Your order is ready."));
            }

            transport.verifyNoInteractions();
        }
    }

    @Test
    void invalidSubjectIsRejectedBeforeTransport() {
        try (MockedStatic<Transport> transport =
                mockStatic(Transport.class)) {

            String[] invalidSubjects = {
                    null,
                    "",
                    "   ",
                    "Order update\nAnother line",
                    "Order update\rAnother line"
            };

            for (String subject : invalidSubjects) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> emailService.sendEmail(
                                "customer@example.com",
                                subject,
                                "Your order is ready."));
            }

            transport.verifyNoInteractions();
        }
    }

    @Test
    void missingBodyIsRejectedBeforeTransport() {
        try (MockedStatic<Transport> transport =
                mockStatic(Transport.class)) {

            for (String body : new String[] {null, "", "   "}) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> emailService.sendEmail(
                                "customer@example.com",
                                "Order update",
                                body));
            }

            transport.verifyNoInteractions();
        }
    }
}