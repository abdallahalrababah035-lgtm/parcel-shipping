package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.model.StatusHistoryEntry;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 19. Each group matches one table of the test document, and each row has the same test case ID.
 * PS000001 is the only shipment. Each row gives its status and payment before the change.
 */
@DisplayName("REQ-019: Advance Shipment Status")
class Req019AdvanceStatusTest extends ShipmentTestBase {

    private TrackingService tracking;
    private Shipment original;

    @BeforeEach
    void setUp() {
        tracking = new TrackingService(shipmentDao, historyDao, lookup, contactValidator, database, CLOCK);
        original = insertShipment(TRACKING_NUMBER, "3.50", NOW);
    }

    @Nested
    @DisplayName("Table 19-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1}, {2}, {3}")
        @CsvSource({
            "TC-019-01, PS000001, CREATED,          PAID,   IN_TRANSIT",
            "TC-019-02, PS000001, IN_TRANSIT,       PAID,   OUT_FOR_DELIVERY",
            "TC-019-03, PS000001, CREATED,          UNPAID, Shipment must be paid before dispatch",
            "TC-019-04, PS000001, OUT_FOR_DELIVERY, PAID,   Shipment cannot be advanced from OUT_FOR_DELIVERY",
            "TC-019-05, PS000001, DELIVERED,        PAID,   Shipment cannot be advanced from DELIVERED",
            "TC-019-06, PS000001, RETURNED,         PAID,   Shipment cannot be advanced from RETURNED",
            "TC-019-07, PS000001, CANCELLED,        UNPAID, Shipment cannot be advanced from CANCELLED",
            "TC-019-08, PS000099, CREATED,          PAID,   Shipment not found",
            "TC-019-09, ABC,      CREATED,          PAID,   Invalid tracking number format"
        })
        void checksOneValueFromEachPartition(
                String id, String trackingNumber, ShipmentStatus status, PaymentStatus payment, String expected) {
            assertEquals(expected, advance(trackingNumber, status, payment));
        }
    }

    @Nested
    @DisplayName("Table 19-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1}, {2}, {3}")
        @CsvSource({
            "TC-019-10, PS00001,   CREATED, PAID, Invalid tracking number format",
            "TC-019-11, PS000001,  CREATED, PAID, IN_TRANSIT",
            "TC-019-12, PS0000001, CREATED, PAID, Invalid tracking number format",
            "TC-019-13, PS000000,  CREATED, PAID, Shipment not found",
            "TC-019-14, PS000002,  CREATED, PAID, Shipment not found"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(
                String id, String trackingNumber, ShipmentStatus status, PaymentStatus payment, String expected) {
            assertEquals(expected, advance(trackingNumber, status, payment));
        }
    }

    @Nested
    @DisplayName("Table 19-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1}, {2}, {3}")
        @CsvSource({
            "TC-019-15, PS000001, CREATED,    PAID,   IN_TRANSIT",
            "TC-019-16, PS000001, IN_TRANSIT, PAID,   OUT_FOR_DELIVERY",
            "TC-019-17, PS000001, DELIVERED,  PAID,   Shipment cannot be advanced from DELIVERED",
            "TC-019-18, PS000001, CREATED,    UNPAID, Shipment must be paid before dispatch"
        })
        void executesEveryStatement(
                String id, String trackingNumber, ShipmentStatus status, PaymentStatus payment, String expected) {
            assertEquals(expected, advance(trackingNumber, status, payment));
        }
    }

    @Nested
    @DisplayName("Table 19-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1}, {2}, {3}")
        @CsvSource({
            "TC-019-19, PS000001, IN_TRANSIT, PAID,   OUT_FOR_DELIVERY",
            "TC-019-20, PS000001, RETURNED,   PAID,   Shipment cannot be advanced from RETURNED",
            "TC-019-21, PS000001, CREATED,    UNPAID, Shipment must be paid before dispatch",
            "TC-019-22, PS000001, CREATED,    PAID,   IN_TRANSIT"
        })
        void takesEveryDecisionOutcome(
                String id, String trackingNumber, ShipmentStatus status, PaymentStatus payment, String expected) {
            assertEquals(expected, advance(trackingNumber, status, payment));
        }
    }

    /**
     * Returns the new status or the error message, and checks what was saved: the new status with its history
     * entry, or the old data after an error.
     */
    private String advance(String trackingNumber, ShipmentStatus status, PaymentStatus payment) {
        shipmentDao.updateStatus(original.id(), status);
        if (payment == PaymentStatus.PAID) {
            insertPayment(original, NOW);
        }
        List<Object> before = savedState();
        try {
            Shipment advanced = tracking.advance(trackingNumber);
            assertEquals(advanced, savedShipment());
            StatusHistoryEntry change = savedHistory().get(savedHistory().size() - 1);
            assertEquals(new StatusHistoryEntry(original.id(), status, advanced.status(), NOW), change);
            return advanced.status().name();
        } catch (ValidationException | NotFoundException | BusinessRuleException error) {
            assertEquals(before, savedState());
            return error.getMessage();
        }
    }
}
