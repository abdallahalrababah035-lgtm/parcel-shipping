package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Payment;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentStatus;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 17. Each group matches one table of the test document, and each row has the same test case ID.
 * Every test pays shipment PS000001 (total 21.10 JOD), changes one value and keeps valid values in the others.
 */
@DisplayName("REQ-017: Record Payment")
class Req017RecordPaymentTest extends ShipmentTestBase {

    private PaymentService payments;
    private Shipment original;

    @BeforeEach
    void setUp() {
        payments = new PaymentService(paymentDao, lookup, CLOCK);
        original = insertShipment(TRACKING_NUMBER, "21.10", NOW);
    }

    @Nested
    @DisplayName("Table 17-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-017-01, amount,          25.00,            PAID with change 3.90",
            "TC-017-02, amount,          10.00,            Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-03, amount,          150.00,           Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-04, amount,          25.555,           Amount received must have at most two decimal places",
            "TC-017-05, amount,          missing,          Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-06, payment,         PAID,             Shipment is already paid",
            "TC-017-07, status,          IN_TRANSIT,       Only a CREATED shipment can be paid",
            "TC-017-08, status,          OUT_FOR_DELIVERY, Only a CREATED shipment can be paid",
            "TC-017-09, status,          DELIVERED,        Only a CREATED shipment can be paid",
            "TC-017-10, status,          RETURNED,         Only a CREATED shipment can be paid",
            "TC-017-11, status,          CANCELLED,        Only a CREATED shipment can be paid",
            "TC-017-12, tracking number, PS000099,         Shipment not found",
            "TC-017-13, tracking number, ABC,              Invalid tracking number format"
        })
        void checksOneValueFromEachPartition(String id, String field, String value, String expected) {
            assertEquals(expected, payWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 17-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-017-14, amount,          21.09,     Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-15, amount,          21.10,     PAID with change 0.00",
            "TC-017-16, amount,          100.00,    PAID with change 78.90",
            "TC-017-17, amount,          100.01,    Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-18, tracking number, PS00001,   Invalid tracking number format",
            "TC-017-19, tracking number, PS000001,  PAID with change 3.90",
            "TC-017-20, tracking number, PS0000001, Invalid tracking number format"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String field, String value, String expected) {
            assertEquals(expected, payWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 17-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-017-21, amount,  25.00,      PAID with change 3.90",
            "TC-017-22, status,  IN_TRANSIT, Only a CREATED shipment can be paid",
            "TC-017-23, payment, PAID,       Shipment is already paid",
            "TC-017-24, amount,  10.00,      Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-25, amount,  25.555,     Amount received must have at most two decimal places"
        })
        void executesEveryStatement(String id, String field, String value, String expected) {
            assertEquals(expected, payWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 17-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-017-26, status,  DELIVERED, Only a CREATED shipment can be paid",
            "TC-017-27, payment, PAID,      Shipment is already paid",
            "TC-017-28, amount,  missing,   Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-29, amount,  21.09,     Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-30, amount,  100.01,    Amount received must be between 21.10 and 100.00 JOD",
            "TC-017-31, amount,  25.555,    Amount received must have at most two decimal places",
            "TC-017-32, amount,  21.10,     PAID with change 0.00"
        })
        void takesEveryDecisionOutcome(String id, String field, String value, String expected) {
            assertEquals(expected, payWith(field, value));
        }
    }

    /**
     * Records 25.00 JOD with one changed value. Returns the payment result or the error message, and checks
     * what was saved: the new payment, or the old data after an error.
     */
    private String payWith(String field, String value) {
        prepareShipment(field, value);
        List<Object> before = savedState();
        String trackingNumber = field.equals("tracking number") ? value : TRACKING_NUMBER;
        try {
            Payment payment = payments.pay(trackingNumber, amountFor(field, value));
            assertEquals(payment, savedPayment().orElseThrow());
            assertEquals(PaymentStatus.PAID, lookup.paymentStatus(savedShipment()));
            return payment.status() + " with change " + payment.change();
        } catch (ValidationException | NotFoundException | BusinessRuleException error) {
            assertEquals(before, savedState());
            return error.getMessage();
        }
    }

    private void prepareShipment(String field, String value) {
        if (field.equals("status")) {
            shipmentDao.updateStatus(original.id(), ShipmentStatus.valueOf(value));
        }
        if (field.equals("payment")) {
            insertPayment(original, NOW);
        }
    }

    private BigDecimal amountFor(String field, String value) {
        if (field.equals("amount")) {
            return value == null ? null : new BigDecimal(value);
        }
        return new BigDecimal("25.00");
    }
}
