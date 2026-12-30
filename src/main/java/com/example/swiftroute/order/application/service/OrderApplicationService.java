package com.example.swiftroute.order.application.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.example.swiftroute.shared.application.port.OutboxRepository;
import com.example.swiftroute.shared.domain.*;
import com.example.swiftroute.shared.infrastructure.persistence.OutboxEventFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.swiftroute.dispatch.domain.model.RouteDispatchedEvent;
import com.example.swiftroute.dispatch.domain.model.RouteStopCompletedEvent;
import com.example.swiftroute.order.application.port.OrderRepository;
import com.example.swiftroute.order.application.port.PricingStrategy;
import com.example.swiftroute.order.domain.model.Order;
import com.example.swiftroute.order.domain.model.OrderCancelledEvent;
import com.example.swiftroute.order.domain.model.OrderConfirmedEvent;
import com.example.swiftroute.order.domain.model.OrderDeliveredEvent;
import com.example.swiftroute.order.domain.model.OrderDispatchedEvent;
import com.example.swiftroute.order.domain.model.OrderLine;
import com.example.swiftroute.order.domain.model.OrderPlacedEvent;
import com.example.swiftroute.order.domain.model.OrderStatus;
import com.example.swiftroute.order.domain.valueObject.DeliveryAddress;
import com.example.swiftroute.shared.EntityNotFoundException;

@Service
public class OrderApplicationService {
    private final OrderRepository orderRepository;
    private final OutboxEventFactory outboxEventFactory;
    private final OutboxRepository outboxRepository;
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private PricingStrategy pricingStrategy;

    public OrderApplicationService(OrderRepository orderRepository, OutboxRepository outboxRepository,OutboxEventFactory outboxEventFactory)
    {
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
        this.outboxEventFactory = outboxEventFactory;
    }

    @Transactional
    public Order placeOrder(UUID customerId, DeliveryAddress deliveryAddress) {
        Order order = Order.place(customerId, deliveryAddress);
//        orderRepository.save(order);
//        eventPublisher.publishEvent(new OrderPlacedEvent(order.getId(), customerId, Instant.now()));
        OrderPlacedEvent event = new OrderPlacedEvent(order.getId(), customerId, Instant.now());
        orderRepository.save(order);
        outboxRepository.save(outboxEventFactory.createOutboxEvent("Order", order.getId(), event, event.occurredAt()));
        System.out.println(">>> OrderPlacedEvent fired for order: " + order.getId());
        return order;
    }

    @Transactional
    public void addLine(UUID orderId, OrderLine orderLine){
        Order order = orderRepository.findById(orderId).orElseThrow(
            () -> EntityNotFoundException.of("Order", orderId));
        order.addLine(orderLine);
        orderRepository.save(order);
    }

    @Transactional
    public void confirmOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(
            () -> EntityNotFoundException.of("Order", orderId));
        order.confirm();
        BigDecimal fee = pricingStrategy.calculate(order);
        order.applyShippingFee(fee);
        OrderConfirmedEvent event = new OrderConfirmedEvent(order.getId(), Instant.now());
        orderRepository.save(order);
        outboxRepository.save(outboxEventFactory.createOutboxEvent("Order", order.getId(), event, event.occurredAt()));
//        eventPublisher.publishEvent(new OrderConfirmedEvent(orderId, Instant.now()));
        System.out.println(">>> OrderConfirmedEvent fired for order: " + orderId);
    }

    @Transactional
    public void cancelOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(
            () -> EntityNotFoundException.of("Order", orderId));
        order.cancel();
        OrderCancelledEvent event = new OrderCancelledEvent(order.getId(), "Unexpected Problem", Instant.now());
        orderRepository.save(order);
//        eventPublisher.publishEvent(new OrderCancelledEvent(orderId, null, Instant.now()));
        outboxRepository.save(outboxEventFactory.createOutboxEvent("Order", order.getId(), event, event.occurredAt()));
        System.out.println(">>> OrderCancelledEvent fired for order: " + orderId);
    }

    @Transactional
    public Order getOrder(UUID orderId) {
        return orderRepository.findById(orderId).orElseThrow(
            () -> EntityNotFoundException.of("Order", orderId));
    }

    public Page<Order> getOrdersByStatus(OrderStatus status, PageRequest pageRequest) {
        return orderRepository.findByStatus(status, pageRequest);
    }

    @Transactional
    public void markDispatched(UUID orderId, UUID routeId){
        Order order = orderRepository.findById(orderId).orElseThrow(
            () -> EntityNotFoundException.of("Order", orderId));
        order.markDispatched();
        orderRepository.save(order);
        OrderDispatchedEvent event = new OrderDispatchedEvent(order.getId(), routeId, Instant.now());
//        eventPublisher.publishEvent(new OrderDispatchedEvent(orderId, routeId, Instant.now()));
        outboxRepository.save(outboxEventFactory.createOutboxEvent("Order", order.getId(), event, event.occurredAt()));
        System.out.println(">>> OrderDispatchedEvent fired for order: " + orderId);
    }

    @Transactional
    public void markDelivered(UUID orderId, UUID routeId){
        Order order = orderRepository.findById(orderId).orElseThrow(
            () -> EntityNotFoundException.of("Order", orderId));
        order.markDelivered();
        orderRepository.save(order);
        OrderDeliveredEvent event = new OrderDeliveredEvent(order.getId(), routeId, Instant.now());
//        eventPublisher.publishEvent(new OrderDeliveredEvent(orderId, routeId, Instant.now()));
        outboxRepository.save(outboxEventFactory.createOutboxEvent("Order", order.getId(), event, event.occurredAt()));
        System.out.println(">>> OrderDeliveredEvent fired for order: " + orderId);
    }

    @EventListener
    public void on(RouteStopCompletedEvent event){
        System.out.println(">>> RouteStopCompletedEvent listened confirm.");
        markDelivered(event.orderId(), event.routeId());
    }

    @EventListener
    public void on(RouteDispatchedEvent event){
        System.out.println(">>> RouteDispatchedEvent listened confirm.");
        for(UUID orderId : event.orderIds()) {
            markDispatched(orderId, event.routeId());
        }
    }

    public void checkAccess(UUID orderId, User user) {
        Order order = getOrder(orderId);
        boolean staff = user.getRole() == Role.ADMIN || user.getRole() == Role.DISPATCHER;
        if (!staff && !order.getCustomerId().equals(user.getId())) {
            throw EntityNotFoundException.of("Order", orderId);
        }
    }


}
