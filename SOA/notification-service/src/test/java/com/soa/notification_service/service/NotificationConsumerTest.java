package com.soa.notification_service.service;

import com.soa.notification_service.dto.NotificationMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationConsumerTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationConsumer notificationConsumer;

    @Test
    void receiveMessage_forwardsToWebsocketAndEmail() {
        NotificationMessage message = new NotificationMessage("user@test.com", "Reset Password", "Click link");

        notificationConsumer.receiveMessage(message);

        verify(messagingTemplate).convertAndSend("/topic/notifications", message);
        verify(emailService).sendSimpleEmail("user@test.com", "Reset Password", "Click link");
    }

    @Test
    void receiveMessage_emailFails_stillCompletesGracefully() {
        NotificationMessage message = new NotificationMessage("user@test.com", "Title", "Body");
        doThrow(new RuntimeException("Email error"))
                .when(emailService).sendSimpleEmail("user@test.com", "Title", "Body");

        assertDoesNotThrow(() -> notificationConsumer.receiveMessage(message));
        verify(messagingTemplate).convertAndSend("/topic/notifications", message);
    }
}
