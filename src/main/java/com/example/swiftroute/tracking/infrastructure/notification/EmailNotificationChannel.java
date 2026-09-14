package com.example.swiftroute.tracking.infrastructure.notification;

import com.example.swiftroute.tracking.application.port.NotificationChannel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;
@Component
@Slf4j
public class EmailNotificationChannel implements NotificationChannel {
    @Override
    public void send(UUID orderId, String eventType, String message) {
        log.info(
                "Sending EMAIL notification: orderId={}, eventType={}, message={}",
                orderId,
                eventType,
                message
        );
    }

    @Override
    public boolean supports(String channelType) {
        return "EMAIL".equalsIgnoreCase(channelType);
    }
}
