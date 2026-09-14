package com.example.swiftroute.dispatch.application.port;

import java.math.BigDecimal;
import java.util.UUID;

public interface OrderDataPort {
    BigDecimal getTotalWeight(UUID orderId);
    BigDecimal getTotalVolume(UUID orderId);
    String getOrderStatus(UUID orderId);
}
