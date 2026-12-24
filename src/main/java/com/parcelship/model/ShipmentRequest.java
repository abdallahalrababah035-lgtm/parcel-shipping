package com.parcelship.model;

import java.math.BigDecimal;

/**
 * Everything the clerk enters for a shipment.
 * The declared value is used only when the parcel is insured.
 */
public record ShipmentRequest(
        long customerId,
        String receiverName,
        String receiverPhone,
        String receiverAddress,
        Parcel parcel,
        int distanceKm,
        ServiceType serviceType,
        boolean insured,
        BigDecimal declaredValue) {
}
