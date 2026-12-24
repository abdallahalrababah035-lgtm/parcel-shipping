package com.parcelship.model;

import java.time.LocalDateTime;

/** One status change. The first entry of a shipment has no previous status. */
public record StatusHistoryEntry(
        long shipmentId,
        ShipmentStatus fromStatus,
        ShipmentStatus toStatus,
        LocalDateTime changedAt) {
}
