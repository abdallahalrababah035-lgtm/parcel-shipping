package com.parcelship.service;

import com.parcelship.config.BusinessRules;
import com.parcelship.dao.PaymentDao;
import com.parcelship.dao.ShipmentDao;
import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Payment;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.Shipment;

/** Finds a shipment and its payment status. Shared by the services that work on one shipment. */
public class ShipmentLookup {

    private final ShipmentDao shipmentDao;
    private final PaymentDao paymentDao;

    public ShipmentLookup(ShipmentDao shipmentDao, PaymentDao paymentDao) {
        this.shipmentDao = shipmentDao;
        this.paymentDao = paymentDao;
    }

    public Shipment find(String trackingNumber) {
        String cleaned = trackingNumber == null ? "" : trackingNumber.trim();
        if (!cleaned.matches(BusinessRules.TRACKING_PATTERN)) {
            throw new ValidationException("Invalid tracking number format");
        }
        return shipmentDao.findByTrackingNumber(cleaned)
                .orElseThrow(() -> new NotFoundException("Shipment not found"));
    }

    /** A shipment without a payment record is UNPAID. */
    public PaymentStatus paymentStatus(Shipment shipment) {
        return paymentDao.findByShipmentId(shipment.id())
                .map(Payment::status)
                .orElse(PaymentStatus.UNPAID);
    }
}
