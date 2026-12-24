package com.parcelship.model;

import java.util.List;

/** What the tracking screen shows for one shipment. */
public record TrackingInfo(
        Shipment shipment,
        PaymentStatus paymentStatus,
        List<StatusHistoryEntry> history) {

    public TrackingInfo {
        history = List.copyOf(history);
    }
}
