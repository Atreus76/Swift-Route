package com.example.swiftroute.dispatch.infrastructure.persistence;

import com.example.swiftroute.dispatch.application.port.OrderDataPort;
import com.example.swiftroute.order.application.port.OrderRepository;
import com.example.swiftroute.order.infrastructure.persistence.OrderMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.UUID;
@Repository
public class OrderAdapter implements OrderDataPort {
    private final OrderMapper orderMapper;

    public  OrderAdapter(OrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }
    @Override
    public BigDecimal getTotalWeight(UUID orderId) {
        return orderMapper.getTotalWeight(orderId);
    }

    @Override
    public BigDecimal getTotalVolume(UUID orderId) {
        return orderMapper.getTotalVolume(orderId);
    }

    @Override
    public String getOrderStatus(UUID orderId) {
        return orderMapper.getOrderStatus(orderId);
    }
}
