package com.example.swiftroute.dispatch.application.service;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.example.swiftroute.shared.application.port.OutboxRepository;
import com.example.swiftroute.shared.infrastructure.persistence.OutboxEventFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.swiftroute.dispatch.application.port.DriverRepository;
import com.example.swiftroute.dispatch.application.port.RouteRepository;
import com.example.swiftroute.dispatch.application.port.VehicleRepository;
import com.example.swiftroute.dispatch.domain.model.Driver;
import com.example.swiftroute.dispatch.domain.model.Route;
import com.example.swiftroute.dispatch.domain.model.RouteDispatchedEvent;
import com.example.swiftroute.dispatch.domain.model.RouteStop;
import com.example.swiftroute.dispatch.domain.model.RouteStopCompletedEvent;
import com.example.swiftroute.dispatch.domain.model.Vehicle;
import com.example.swiftroute.shared.EntityNotFoundException;

@Service
public class DispatchApplicationService {
    private final RouteRepository routeRepository;
    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;
    private final OutboxEventFactory outboxEventFactory;
    private final OutboxRepository outboxRepository;
    private ApplicationEventPublisher eventPublisher;

    public DispatchApplicationService(RouteRepository routeRepository, DriverRepository driverRepository,
            VehicleRepository vehicleRepository, ApplicationEventPublisher eventPublisher, OutboxEventFactory outboxEventFactory,
            OutboxRepository outboxRepository) {
        this.routeRepository = routeRepository;
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
        this.eventPublisher = eventPublisher;
        this.outboxEventFactory = outboxEventFactory;
        this.outboxRepository =  outboxRepository;
    }

    @Transactional
    public Route createRoute(Date plannedDate) {
        Route route = Route.create(plannedDate);
        routeRepository.save(route);
        return route;
    }

    @Transactional
    public void assignDriver(UUID routeId, UUID driverId, UUID vehicleId) {
        Route route = routeRepository.findById(routeId).orElseThrow(
                () -> EntityNotFoundException.of("Route", routeId));
        Driver driver = driverRepository.findById(driverId).orElseThrow(
                () -> EntityNotFoundException.of("Driver", driverId));
        // System.out.println("Driver name: " + driver.getName());
        // System.out.println("Driver status: " + driver.getStatus());
        Vehicle vehicle = vehicleRepository.findById(vehicleId).orElseThrow(
                () -> EntityNotFoundException.of("Vehicle", vehicleId));

        route.assignDriver(driver, vehicle);
        driver.markOnRoute();
        vehicle.markReserved();

        routeRepository.save(route);
        driverRepository.save(driver);
        vehicleRepository.save(vehicle);
    }

    @Transactional
    public void addStop(UUID routeId, UUID orderId, int stopSequence) {
        Route route = routeRepository.findById(routeId).orElseThrow(
                () -> EntityNotFoundException.of("Route", routeId));
        RouteStop stop = RouteStop.of(routeId, orderId, stopSequence, Instant.now());
        System.out.println("Created routeStop: " + stop.getId());
        route.addStop(stop);

        routeRepository.save(route);
    }

    @Transactional
    public void dispatchRoute(UUID routeId) {
        Route route = routeRepository.findById(routeId).orElseThrow(
                () -> EntityNotFoundException.of("Route", routeId));
        Vehicle vehicle = vehicleRepository.findById(route.getVehicleId()).orElseThrow(
                () -> EntityNotFoundException.of("Vehicle", route.getVehicleId()));

        route.dispatch();
        vehicle.markInUse();
        
        routeRepository.save(route);
        vehicleRepository.save(vehicle);
        List<UUID> orderIds = route.getStops().stream()
                .map(RouteStop::getOrderId)
                .collect(Collectors.toList());
//        eventPublisher.publishEvent(new RouteDispatchedEvent(routeId, orderIds, Instant.now()));
        RouteDispatchedEvent event = new RouteDispatchedEvent(routeId, orderIds, Instant.now());
        outboxRepository.save(outboxEventFactory.createOutboxEvent("RouteDispatchedEvent", routeId, event, event.occurredAt()));


    }

    @Transactional
    public void completeRoute(UUID routeId) {
        Route route = routeRepository.findById(routeId).orElseThrow(
                () -> EntityNotFoundException.of("Route", routeId));
        Vehicle vehicle = vehicleRepository.findById(route.getVehicleId()).orElseThrow(
                () -> EntityNotFoundException.of("Vehicle", route.getVehicleId()));
        Driver driver = driverRepository.findById(route.getDriverId()).orElseThrow(
                () -> EntityNotFoundException.of("Driver", route.getDriverId()));

        route.complete();
        vehicle.markAvailable();
        driver.markAvailable();

        routeRepository.save(route);
        vehicleRepository.save(vehicle);
        driverRepository.save(driver);
    }

    public Route getRoute(UUID routeId) {
        return routeRepository.findById(routeId).orElseThrow(
                () -> EntityNotFoundException.of("Route", routeId));
    }

    @Transactional
    public Driver createDriver(String name, String licenseNumber, String phoneNumber) {
        Driver driver = Driver.register(name, licenseNumber, phoneNumber);
        driverRepository.save(driver);
        return driver;
    }

    @Transactional
    public Vehicle createVehicle(String type, String licensePlate, BigDecimal maxWeightKg, BigDecimal maxVolumeM3) {
        Vehicle vehicle = Vehicle.register(UUID.randomUUID(), type, licensePlate, maxWeightKg, maxVolumeM3);
        vehicleRepository.save(vehicle);
        return vehicle;
    }

    @Transactional
    public void completeStop(UUID routeId, UUID stopId) {
        Route route = routeRepository.findById(routeId).orElseThrow(
                () -> EntityNotFoundException.of("Route", routeId));

        RouteStop stop = route.getStops().stream()
                .filter(s -> s.getId().equals(stopId))
                .findFirst()
                .orElseThrow(() -> EntityNotFoundException.of("RouteStop", stopId));
        route.completeStop(stopId);
        routeRepository.save(route);
//        eventPublisher.publishEvent(new RouteStopCompletedEvent(routeId, stop.getOrderId(), Instant.now()));
        RouteStopCompletedEvent event = new RouteStopCompletedEvent(routeId, stopId, Instant.now());
        outboxRepository.save(outboxEventFactory.createOutboxEvent("RouteStopCompletedEvent", routeId, event, event.occurredAt()));
        System.out.println(">>> RouteStopCompletedEvent fired for order: " + stop.getOrderId());
    }

    public Driver getDriver(UUID driverId) {
        return driverRepository.findById(driverId).orElseThrow(
                () -> EntityNotFoundException.of("Driver", driverId));
    }

    public Vehicle getVehicle(UUID vehicleId) {
        return vehicleRepository.findById(vehicleId).orElseThrow(
                () -> EntityNotFoundException.of("Vehicle", vehicleId));
    }

}
