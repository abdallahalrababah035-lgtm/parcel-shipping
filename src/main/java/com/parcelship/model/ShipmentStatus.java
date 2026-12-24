package com.parcelship.model;

/** Every stage a shipment can be in. */
public enum ShipmentStatus {
    CREATED(true),
    IN_TRANSIT(true),
    OUT_FOR_DELIVERY(true),
    DELIVERED(false),
    RETURNED(false),
    CANCELLED(false);

    private final boolean active;

    ShipmentStatus(boolean active) {
        this.active = active;
    }

    /** An active shipment is one that is not finished yet. */
    public boolean isActive() {
        return active;
    }
}
