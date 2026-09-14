package com.example.swiftroute.dispatch.application.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
@Component
public class CapacityConstraintChecker {
    public boolean check(BigDecimal weight, BigDecimal volume,
                         BigDecimal maxWeight, BigDecimal maxVolume) {
        if (weight == null || weight.compareTo(BigDecimal.ZERO) <= 0 ||
            volume == null || volume.compareTo(BigDecimal.ZERO) <= 0){
            return false;
        }

        if (weight.compareTo(maxWeight) > 0 || volume.compareTo(maxVolume) > 0){
            return false;
        }

        return true;
    }
}
