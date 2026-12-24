package com.parcelship.service;

import com.parcelship.config.BusinessRules;
import com.parcelship.dao.ShipmentDao;
import com.parcelship.dao.StatusHistoryDao;
import com.parcelship.dao.TransactionRunner;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.model.StatusHistoryEntry;
import com.parcelship.model.TrackingInfo;
import com.parcelship.validation.ContactValidator;
import java.time.Clock;
import java.time.LocalDateTime;

/** Follows a shipment from dispatch to delivery. */
public class TrackingService {

    private final ShipmentDao shipmentDao;
    private final StatusHistoryDao historyDao;
    private final ShipmentLookup lookup;
    private final ContactValidator contactValidator;
    private final TransactionRunner transactions;
    private final Clock clock;

    public TrackingService(ShipmentDao shipmentDao, StatusHistoryDao historyDao, ShipmentLookup lookup,
            ContactValidator contactValidator, TransactionRunner transactions, Clock clock) {
        this.shipmentDao = shipmentDao;
        this.historyDao = historyDao;
        this.lookup = lookup;
        this.contactValidator = contactValidator;
        this.transactions = transactions;
        this.clock = clock;
    }

    /** REQ-018 */
    public TrackingInfo track(String trackingNumber) {
        Shipment shipment = lookup.find(trackingNumber);
        return new TrackingInfo(shipment, lookup.paymentStatus(shipment),
                historyDao.findByShipmentId(shipment.id()));
    }

    /** REQ-019: CREATED to IN_TRANSIT, or IN_TRANSIT to OUT_FOR_DELIVERY. */
    public Shipment advance(String trackingNumber) {
        Shipment shipment = lookup.find(trackingNumber);
        ShipmentStatus nextStatus = nextStatus(shipment);
        LocalDateTime now = LocalDateTime.now(clock);
        return saveChange(shipment, nextStatus, now,
                () -> shipmentDao.updateStatus(shipment.id(), nextStatus));
    }

    /** REQ-020 */
    public Shipment confirmDelivery(String trackingNumber, String receivedBy) {
        Shipment shipment = lookup.find(trackingNumber);
        requireOutForDelivery(shipment);
        String validName = contactValidator.validateName(receivedBy);
        LocalDateTime now = LocalDateTime.now(clock);
        return saveChange(shipment, ShipmentStatus.DELIVERED, now,
                () -> shipmentDao.markDelivered(shipment.id(), validName, now));
    }

    /** REQ-021: the third failed attempt returns the shipment to the sender. */
    public Shipment recordFailedAttempt(String trackingNumber) {
        Shipment shipment = lookup.find(trackingNumber);
        requireOutForDelivery(shipment);
        int attempts = shipment.failedAttempts() + 1;
        ShipmentStatus nextStatus = attempts >= BusinessRules.MAX_FAILED_ATTEMPTS
                ? ShipmentStatus.RETURNED
                : ShipmentStatus.IN_TRANSIT;
        LocalDateTime now = LocalDateTime.now(clock);
        return saveChange(shipment, nextStatus, now,
                () -> shipmentDao.recordFailedAttempt(shipment.id(), attempts, nextStatus));
    }

    private ShipmentStatus nextStatus(Shipment shipment) {
        if (shipment.status() == ShipmentStatus.IN_TRANSIT) {
            return ShipmentStatus.OUT_FOR_DELIVERY;
        }
        if (shipment.status() != ShipmentStatus.CREATED) {
            throw new BusinessRuleException("Shipment cannot be advanced from " + shipment.status());
        }
        if (lookup.paymentStatus(shipment) != PaymentStatus.PAID) {
            throw new BusinessRuleException("Shipment must be paid before dispatch");
        }
        return ShipmentStatus.IN_TRANSIT;
    }

    private void requireOutForDelivery(Shipment shipment) {
        if (shipment.status() != ShipmentStatus.OUT_FOR_DELIVERY) {
            throw new BusinessRuleException("Shipment is not out for delivery");
        }
    }

    /** Saves the change and its history entry together. */
    private Shipment saveChange(Shipment shipment, ShipmentStatus newStatus, LocalDateTime now, Runnable change) {
        return transactions.inTransaction(() -> {
            change.run();
            historyDao.insert(new StatusHistoryEntry(shipment.id(), shipment.status(), newStatus, now));
            return lookup.find(shipment.trackingNumber());
        });
    }
}
