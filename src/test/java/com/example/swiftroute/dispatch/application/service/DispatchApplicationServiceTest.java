package com.example.swiftroute.dispatch.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import com.example.swiftroute.dispatch.application.port.DriverRepository;
import com.example.swiftroute.dispatch.application.port.RouteRepository;
import com.example.swiftroute.dispatch.application.port.VehicleRepository;
import com.example.swiftroute.dispatch.domain.model.Route;
import com.example.swiftroute.dispatch.domain.model.RouteStatus;
import com.example.swiftroute.dispatch.domain.model.RouteStop;
import com.example.swiftroute.dispatch.domain.model.RouteStopCompletedEvent;
import com.example.swiftroute.dispatch.infrastructure.persistence.OrderAdapter;
import com.example.swiftroute.shared.application.port.OutboxRepository;
import com.example.swiftroute.shared.infrastructure.persistence.OutboxEventFactory;

class DispatchApplicationServiceTest {

    private final RouteRepository routeRepository = mock(RouteRepository.class);
    private final OutboxEventFactory outboxEventFactory = mock(OutboxEventFactory.class);

    private final DispatchApplicationService service = new DispatchApplicationService(
            routeRepository,
            mock(DriverRepository.class),
            mock(VehicleRepository.class),
            mock(ApplicationEventPublisher.class),
            outboxEventFactory,
            mock(OutboxRepository.class),
            mock(OrderAdapter.class),
            new CapacityConstraintChecker());

    @Test
    void completeStop_publishesTheOrderIdOfTheStop() {
        UUID routeId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        RouteStop stop = RouteStop.of(routeId, orderId, 1, Instant.now().plus(1, ChronoUnit.HOURS));
        Route route = Route.reconstitute(routeId, UUID.randomUUID(), UUID.randomUUID(),
                RouteStatus.IN_PROGRESS, Date.valueOf("2026-12-28"), List.of(stop));
        when(routeRepository.findById(routeId)).thenReturn(Optional.of(route));

        service.completeStop(routeId, stop.getId());

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(outboxEventFactory).createOutboxEvent(eq("RouteStop"), eq(routeId), captor.capture(), any());
        RouteStopCompletedEvent event = assertInstanceOf(RouteStopCompletedEvent.class, captor.getValue());
        assertEquals(orderId, event.orderId());
        assertEquals(routeId, event.routeId());
    }
}
