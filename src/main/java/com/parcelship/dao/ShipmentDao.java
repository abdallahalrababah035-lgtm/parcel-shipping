package com.parcelship.dao;

import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Saves and finds shipments. */
public interface ShipmentDao {

    /** The number to use in the next tracking number. */
    long nextNumber();

    /** Saves a new CREATED shipment and returns its id. */
    long insert(String trackingNumber, ShipmentRequest details, int discountPercent,
            BigDecimal total, LocalDateTime createdAt);

    void updateDetails(long id, ShipmentRequest details, int discountPercent, BigDecimal total);

    void updateStatus(long id, ShipmentStatus status);

    void cancel(long id, String reason);

    void markDelivered(long id, String receivedBy, LocalDateTime deliveredAt);

    void recordFailedAttempt(long id, int failedAttempts, ShipmentStatus newStatus);

    Optional<Shipment> findByTrackingNumber(String trackingNumber);

    /** All shipments, newest first. */
    List<Shipment> findAll();

    int countActiveByCustomer(long customerId);

    int countDeliveredByCustomer(long customerId);
}
