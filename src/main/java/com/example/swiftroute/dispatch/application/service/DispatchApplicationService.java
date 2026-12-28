package com.example.swiftroute.dispatch.application.service;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.example.swiftroute.dispatch.infrastructure.persistence.OrderAdapter;
import com.example.swiftroute.shared.application.port.OutboxRepository;
import com.example.swiftroute.shared.exception.CapacityExceededException;
import com.example.swiftroute.shared.infrastructure.persistence.OutboxEventFactory;
import jakarta.validation.ValidationException;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
public class DispatchApplicationService {
    private final RouteRepository routeRepository;
    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;
    private final OutboxEventFactory outboxEventFactory;
    private final OutboxRepository outboxRepository;
    private final OrderAdapter orderAdapter;
    private final CapacityConstraintChecker capacityConstraintChecker;
    private ApplicationEventPublisher eventPublisher;

    public DispatchApplicationService(RouteRepository routeRepository, DriverRepository driverRepository,
            VehicleRepository vehicleRepository, ApplicationEventPublisher eventPublisher, OutboxEventFactory outboxEventFactory,
            OutboxRepository outboxRepository, OrderAdapter orderAdapter, CapacityConstraintChecker capacityConstraintChecker) {
        this.routeRepository = routeRepository;
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
        this.eventPublisher = eventPublisher;
        this.outboxEventFactory = outboxEventFactory;
        this.outboxRepository =  outboxRepository;
        this.orderAdapter = orderAdapter;
        this.capacityConstraintChecker = capacityConstraintChecker;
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
        RouteStop stop = RouteStop.of(routeId, orderId, stopSequence, Instant.now().plus(1, ChronoUnit.HOURS));
        System.out.println("Created routeStop: " + stop.getId());
        String status = orderAdapter.getOrderStatus(orderId);
        if (!"CONFIRMED".equals(status)) {
            throw new ValidationException(
                    "Only confirmed orders can be added to a route");
        }
        route.addStop(stop);

        routeRepository.save(route);
    }

    @Transactional
    public void dispatchRoute(UUID routeId) {
        Route route = routeRepository.findById(routeId).orElseThrow(
                () -> EntityNotFoundException.of("Route", routeId));
        Vehicle vehicle = vehicleRepository.findById(route.getVehicleId()).orElseThrow(
                () -> EntityNotFoundException.of("Vehicle", route.getVehicleId()));
        BigDecimal totalWeight = BigDecimal.ZERO;
        BigDecimal totalVolume = BigDecimal.ZERO;

        for (RouteStop stop : route.getStops()) {
            BigDecimal weight = orderAdapter.getTotalWeight(stop.getOrderId());
            BigDecimal volume = orderAdapter.getTotalVolume(stop.getOrderId());
            totalWeight = totalWeight.add(weight);
            totalVolume = totalVolume.add(volume);
        }
        log.info(
                "Capacity check: routeId={}, totalWeight={}, maxWeight={}, totalVolume={}, maxVolume={}",
                routeId,
                totalWeight,
                vehicle.getMaxWeightKg(),
                totalVolume,
                vehicle.getMaxVolumeM3()
        );
        boolean check = capacityConstraintChecker.check(totalWeight, totalVolume,
                vehicle.getMaxWeightKg(), vehicle.getMaxVolumeM3());
        log.info("Capacity check result: {}", check);
        if (check){
            route.dispatch();
            vehicle.markInUse();

            routeRepository.save(route);
            vehicleRepository.save(vehicle);
            List<UUID> orderIds = route.getStops().stream()
                    .map(RouteStop::getOrderId)
                    .collect(Collectors.toList());
//        eventPublisher.publishEvent(new RouteDispatchedEvent(routeId, orderIds, Instant.now()));
            RouteDispatchedEvent event = new RouteDispatchedEvent(routeId, orderIds, Instant.now());
            outboxRepository.save(outboxEventFactory.createOutboxEvent("Route", routeId, event, event.occurredAt()));

        }else {
            throw new CapacityExceededException(vehicle.getMaxWeightKg(),totalWeight,
                    vehicle.getMaxVolumeM3(), totalVolume);
        }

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
        RouteStopCompletedEvent event = new RouteStopCompletedEvent(routeId, stop.getOrderId(), Instant.now());
        outboxRepository.save(outboxEventFactory.createOutboxEvent("RouteStop", routeId, event, event.occurredAt()));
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
