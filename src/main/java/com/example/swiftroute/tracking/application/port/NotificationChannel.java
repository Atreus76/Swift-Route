package com.example.swiftroute.tracking.application.port;

import java.util.UUID;

public interface NotificationChannel {
    void send(UUID orderId, String eventType, String message);
    boolean supports(String channelType);
}