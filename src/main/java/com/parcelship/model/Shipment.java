package com.parcelship.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A saved shipment: the entered details plus its price and progress. */
public record Shipment(
        long id,
        String trackingNumber,
        ShipmentRequest details,
        int discountPercent,
        BigDecimal total,
        ShipmentStatus status,
        int failedAttempts,
        String cancelReason,
        String receivedBy,
        LocalDateTime createdAt,
        LocalDateTime deliveredAt) {
}
