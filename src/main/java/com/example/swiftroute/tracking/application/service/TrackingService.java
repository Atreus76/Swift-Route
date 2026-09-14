package com.example.swiftroute.tracking.application.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.example.swiftroute.tracking.application.port.NotificationChannel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.example.swiftroute.order.domain.model.OrderConfirmedEvent;
import com.example.swiftroute.order.domain.model.OrderDeliveredEvent;
import com.example.swiftroute.order.domain.model.OrderDispatchedEvent;
import com.example.swiftroute.tracking.application.port.TrackingRepository;
import com.example.swiftroute.tracking.domain.model.TrackingEvent;
import com.example.swiftroute.tracking.domain.model.TrackingEventType;
@Service
@Slf4j
public class TrackingService {
    
    private final TrackingRepository trackingRepository;
    private final List<NotificationChannel>  notificationChannels;

    public TrackingService (TrackingRepository trackingRepository, List<NotificationChannel> notificationChannels) {
        this.trackingRepository = trackingRepository;
        this.notificationChannels = notificationChannels;
    }

    @EventListener
    public void on(OrderDispatchedEvent event){
        TrackingEvent trackingEvent = TrackingEvent.create(TrackingEventType.OUT_FOR_DELIVERY, "Order dispatched", event.orderId(), event.routeId());
        System.out.println(">>> TrackingService received OrderDispatchedEvent for order: " + event.orderId());
        trackingRepository.save(trackingEvent);
        notifyAllChannels(
                event.orderId(),
                "OrderDispatchedEvent",
                "Order dispatched"
        );
    }

    @EventListener
    public void on(OrderDeliveredEvent event){
        TrackingEvent trackingEvent = TrackingEvent.create(TrackingEventType.DELIVERED, "Order delivered", event.orderId(), event.routeId());
        System.out.println(">>> TrackingService received OrderDeliveredEvent for order: " + event.orderId());
        trackingRepository.save(trackingEvent);
        notifyAllChannels(
                event.orderId(),
                "OrderDeliveredEvent",
                "Order delivered"
        );
    }

    @EventListener
    public void on(OrderConfirmedEvent event){
        TrackingEvent trackingEvent = TrackingEvent.create(TrackingEventType.ORDER_CREATED, "Order Confirmed", event.orderId(), null);
        System.out.println(">>> TrackingService received OrderConfirmedEvent for order: " + event.orderId());
        trackingRepository.save(trackingEvent);
        notifyAllChannels(
                event.orderId(),
                "OrderConfirmedEvent",
                "Order confirmed"
        );
    }

    public List<TrackingEvent> getTrackingEventByOrderId(UUID orderId){
        return trackingRepository.findByOrderId(orderId);
    }

    public void addTrackingEvent(TrackingEvent event){
        trackingRepository.save(event);
    }

    private void notifyAllChannels
            (UUID orderId, String eventType,
             String message){
        for (NotificationChannel channel : notificationChannels) {
            try {
                channel.send(orderId, eventType, message);
            } catch (Exception e) {
                log.error(
                        "Failed to send notification: orderId={}, eventType={}",
                        orderId,
                        eventType,
                        e
                );
            }
        }
    }

    private void notifyChannels(
            UUID orderId,
            String eventType,
            String message,
            String channelType
    ){
        for (NotificationChannel channel : notificationChannels) {
            if (!channel.supports(channelType)) {
                continue;
            }

            try {
                channel.send(orderId, eventType, message);
            } catch (Exception e) {
                log.error(
                        "Failed to send {} notification: orderId={}, eventType={}",
                        channelType,
                        orderId,
                        eventType,
                        e
                );
            }
        }
    }

    
    
}
