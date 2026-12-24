package com.parcelship.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** The single cash payment of a shipment. */
public record Payment(
        long id,
        long shipmentId,
        BigDecimal amountDue,
        BigDecimal amountReceived,
        PaymentStatus status,
        LocalDateTime paidAt,
        LocalDateTime refundedAt) {

    /** Money to give back to the customer at payment time. */
    public BigDecimal change() {
        return amountReceived.subtract(amountDue);
    }
}
