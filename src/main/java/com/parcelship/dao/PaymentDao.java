package com.parcelship.dao;

import com.parcelship.model.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/** Saves and finds payments. A shipment without a payment is unpaid. */
public interface PaymentDao {

    /** Saves a PAID payment and returns its id. */
    long insert(long shipmentId, BigDecimal amountDue, BigDecimal amountReceived, LocalDateTime paidAt);

    void markRefunded(long shipmentId, LocalDateTime refundedAt);

    Optional<Payment> findByShipmentId(long shipmentId);
}
