package com.example.swiftroute.shared.domain;

import com.example.swiftroute.order.domain.model.OrderStatus;

public enum OutboxStatus {
    PENDING,
    PROCESSING,
    PROCESSED;

    public boolean canTransitionTo(OutboxStatus newStatus) {
        switch (this) {
            case PENDING:
                return newStatus == PROCESSING;
            case PROCESSING:
                return newStatus == PROCESSED;
            case PROCESSED:
                return false;
            default:
                return false;
        }
    }
}
