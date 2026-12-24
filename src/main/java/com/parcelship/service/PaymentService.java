package com.parcelship.service;

import com.parcelship.config.BusinessRules;
import com.parcelship.dao.PaymentDao;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Payment;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

/** Records full cash payments. */
public class PaymentService {

    private final PaymentDao paymentDao;
    private final ShipmentLookup lookup;
    private final Clock clock;

    public PaymentService(PaymentDao paymentDao, ShipmentLookup lookup, Clock clock) {
        this.paymentDao = paymentDao;
        this.lookup = lookup;
        this.clock = clock;
    }

    /** REQ-017 */
    public Payment pay(String trackingNumber, BigDecimal amountReceived) {
        Shipment shipment = lookup.find(trackingNumber);
        if (shipment.status() != ShipmentStatus.CREATED) {
            throw new BusinessRuleException("Only a CREATED shipment can be paid");
        }
        if (lookup.paymentStatus(shipment) != PaymentStatus.UNPAID) {
            throw new BusinessRuleException("Shipment is already paid");
        }
        validateAmount(amountReceived, shipment.total());
        LocalDateTime now = LocalDateTime.now(clock);
        long id = paymentDao.insert(shipment.id(), shipment.total(), amountReceived, now);
        return new Payment(id, shipment.id(), shipment.total(), amountReceived, PaymentStatus.PAID, now, null);
    }

    private void validateAmount(BigDecimal amount, BigDecimal total) {
        if (amount == null || amount.compareTo(total) < 0 || amount.compareTo(BusinessRules.PAYMENT_MAX) > 0) {
            throw new ValidationException("Amount received must be between " + total
                    + " and " + BusinessRules.PAYMENT_MAX + " JOD");
        }
        if (amount.stripTrailingZeros().scale() > BusinessRules.MONEY_DECIMALS) {
            throw new ValidationException("Amount received must have at most two decimal places");
        }
    }
}
