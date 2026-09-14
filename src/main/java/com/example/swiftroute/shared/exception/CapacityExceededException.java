package com.example.swiftroute.shared.exception;

import java.math.BigDecimal;

public class CapacityExceededException extends RuntimeException {
    private final BigDecimal vehicleWeight;
    private final BigDecimal totalLoad;
    private final BigDecimal vehicleVolume;
    private final BigDecimal totalVolume;

    public CapacityExceededException(
            BigDecimal vehicleWeight,
            BigDecimal totalLoad,
            BigDecimal vehicleVolume,
            BigDecimal totalVolume
    ) {
        super(String.format(
                "Vehicle capacity exceeded: Vehicle max weight=%.2f, total weight=%.2f," +
                        "Vehicle max volume=%.2f, total volume=%.2f",
                vehicleWeight,
                totalLoad,
                vehicleVolume,
                totalVolume
        ));

        this.vehicleWeight = vehicleWeight;
        this.totalLoad = totalLoad;
        this.vehicleVolume = vehicleVolume;
        this.totalVolume = totalVolume;
    }

    public BigDecimal getVehicleWeight() {
        return vehicleWeight;
    }

    public BigDecimal getTotalLoad() {
        return totalLoad;
    }

    public BigDecimal getVehicleVolume() {
        return vehicleVolume;
    }

    public BigDecimal getTotalVolume() {
        return totalVolume;
    }
}
