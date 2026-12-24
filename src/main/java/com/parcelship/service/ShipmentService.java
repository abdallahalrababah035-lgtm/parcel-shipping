package com.parcelship.service;

import com.parcelship.config.BusinessRules;
import com.parcelship.dao.CustomerDao;
import com.parcelship.dao.PaymentDao;
import com.parcelship.dao.ShipmentDao;
import com.parcelship.dao.StatusHistoryDao;
import com.parcelship.dao.TransactionRunner;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.model.Customer;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.PriceBreakdown;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.model.StatusHistoryEntry;
import com.parcelship.validation.ContactValidator;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Prices, creates, edits and cancels shipments. */
public class ShipmentService {

    private static final BigDecimal NO_REFUND = new BigDecimal("0.00");

    private final ShipmentDao shipmentDao;
    private final CustomerDao customerDao;
    private final PaymentDao paymentDao;
    private final StatusHistoryDao historyDao;
    private final ShipmentLookup lookup;
    private final PricingService pricingService;
    private final ContactValidator contactValidator;
    private final TransactionRunner transactions;
    private final Clock clock;

    public ShipmentService(ShipmentDao shipmentDao, CustomerDao customerDao, PaymentDao paymentDao,
            StatusHistoryDao historyDao, ShipmentLookup lookup, PricingService pricingService,
            ContactValidator contactValidator, TransactionRunner transactions, Clock clock) {
        this.shipmentDao = shipmentDao;
        this.customerDao = customerDao;
        this.paymentDao = paymentDao;
        this.historyDao = historyDao;
        this.lookup = lookup;
        this.pricingService = pricingService;
        this.contactValidator = contactValidator;
        this.transactions = transactions;
        this.clock = clock;
    }

    /** REQ-016: shows the price without saving anything. */
    public PriceBreakdown quote(ShipmentRequest request) {
        requireActiveCustomer(request.customerId());
        int delivered = shipmentDao.countDeliveredByCustomer(request.customerId());
        return pricingService.calculateTotal(request, delivered);
    }

    /** REQ-005 */
    public Shipment create(ShipmentRequest request) {
        ShipmentRequest details = withValidReceiver(request);
        PriceBreakdown price = quote(details);
        LocalDateTime now = LocalDateTime.now(clock);
        return transactions.inTransaction(() -> {
            String trackingNumber = nextTrackingNumber();
            long id = shipmentDao.insert(trackingNumber, details, price.discountPercent(), price.total(), now);
            historyDao.insert(new StatusHistoryEntry(id, null, ShipmentStatus.CREATED, now));
            return lookup.find(trackingNumber);
        });
    }

    /** REQ-008 */
    public Shipment editUnpaid(String trackingNumber, ShipmentRequest request) {
        Shipment shipment = lookup.find(trackingNumber);
        requireCreated(shipment, "edited");
        if (lookup.paymentStatus(shipment) != PaymentStatus.UNPAID) {
            throw new BusinessRuleException("A paid shipment cannot be edited");
        }
        ShipmentRequest details = withValidReceiver(request);
        PriceBreakdown price = quote(details);
        shipmentDao.updateDetails(shipment.id(), details, price.discountPercent(), price.total());
        return lookup.find(shipment.trackingNumber());
    }

    /** REQ-009: returns the refunded amount, which is 0.00 for an unpaid shipment. */
    public BigDecimal cancel(String trackingNumber, String reason) {
        Shipment shipment = lookup.find(trackingNumber);
        requireCreated(shipment, "cancelled");
        String validReason = contactValidator.validateText(reason, "Cancellation reason",
                BusinessRules.CANCEL_REASON_MIN_LENGTH, BusinessRules.CANCEL_REASON_MAX_LENGTH);
        boolean paid = lookup.paymentStatus(shipment) == PaymentStatus.PAID;
        LocalDateTime now = LocalDateTime.now(clock);
        return transactions.inTransaction(() -> {
            shipmentDao.cancel(shipment.id(), validReason);
            historyDao.insert(new StatusHistoryEntry(
                    shipment.id(), shipment.status(), ShipmentStatus.CANCELLED, now));
            if (!paid) {
                return NO_REFUND;
            }
            paymentDao.markRefunded(shipment.id(), now);
            return shipment.total();
        });
    }

    public Shipment find(String trackingNumber) {
        return lookup.find(trackingNumber);
    }

    public List<Shipment> findAll() {
        return shipmentDao.findAll();
    }

    private void requireActiveCustomer(long customerId) {
        Customer customer = customerDao.findById(customerId)
                .orElseThrow(() -> new NotFoundException("Customer not found"));
        if (!customer.isActive()) {
            throw new BusinessRuleException("Customer is inactive");
        }
    }

    private void requireCreated(Shipment shipment, String action) {
        if (shipment.status() != ShipmentStatus.CREATED) {
            throw new BusinessRuleException("Only a CREATED shipment can be " + action);
        }
    }

    private ShipmentRequest withValidReceiver(ShipmentRequest request) {
        return new ShipmentRequest(
                request.customerId(),
                contactValidator.validateName(request.receiverName()),
                contactValidator.validatePhone(request.receiverPhone()),
                contactValidator.validateAddress(request.receiverAddress()),
                request.parcel(),
                request.distanceKm(),
                request.serviceType(),
                request.insured(),
                request.declaredValue());
    }

    private String nextTrackingNumber() {
        return BusinessRules.TRACKING_PREFIX + String.format("%06d", shipmentDao.nextNumber());
    }
}
