package com.parcelship.model;

import java.time.LocalDateTime;

/** A registered sender. */
public record Customer(
        long id,
        String name,
        String phone,
        String address,
        CustomerStatus status,
        LocalDateTime createdAt) {

    public boolean isActive() {
        return status == CustomerStatus.ACTIVE;
    }
}
