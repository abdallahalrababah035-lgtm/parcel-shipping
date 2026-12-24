package com.parcelship.model;

/** Payment state of a shipment. UNPAID means that no payment record exists. */
public enum PaymentStatus {
    UNPAID,
    PAID,
    REFUNDED
}
