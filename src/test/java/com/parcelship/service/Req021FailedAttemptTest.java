package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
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
 * Requirement 21. Each group matches one table of the test document, and each row has the same test case ID.
 * PS000001 is the only shipment. Each row gives its status and its number of earlier failed attempts.
 */
@DisplayName("REQ-021: Record Failed Delivery Attempt")
class Req021FailedAttemptTest extends ShipmentTestBase {

    private TrackingService tracking;
    private Shipment original;

    @BeforeEach
    void setUp() {
        tracking = new TrackingService(shipmentDao, historyDao, lookup, contactValidator, database, CLOCK);
        original = insertShipment(TRACKING_NUMBER, "3.50", NOW);
    }

    @Nested
    @DisplayName("Table 21-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1}, {2}, {3} earlier attempts")
        @CsvSource({
            "TC-021-01, PS000001, OUT_FOR_DELIVERY, 0, IN_TRANSIT after attempt 1",
            "TC-021-02, PS000001, OUT_FOR_DELIVERY, 2, RETURNED after attempt 3",
            "TC-021-03, PS000001, CREATED,          0, Shipment is not out for delivery",
            "TC-021-04, PS000001, IN_TRANSIT,       0, Shipment is not out for delivery",
            "TC-021-05, PS000001, DELIVERED,        0, Shipment is not out for delivery",
            "TC-021-06, PS000001, RETURNED,         0, Shipment is not out for delivery",
            "TC-021-07, PS000001, CANCELLED,        0, Shipment is not out for delivery",
            "TC-021-08, PS000099, OUT_FOR_DELIVERY, 0, Shipment not found",
            "TC-021-09, ABC,      OUT_FOR_DELIVERY, 0, Invalid tracking number format"
        })
        void checksOneValueFromEachPartition(
                String id, String trackingNumber, ShipmentStatus status, int earlierAttempts, String expected) {
            assertEquals(expected, failWith(trackingNumber, status, earlierAttempts));
        }
    }

    @Nested
    @DisplayName("Table 21-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1}, {2}, {3} earlier attempts")
        @CsvSource({
            "TC-021-10, PS000001,  OUT_FOR_DELIVERY, 0, IN_TRANSIT after attempt 1",
            "TC-021-11, PS000001,  OUT_FOR_DELIVERY, 1, IN_TRANSIT after attempt 2",
            "TC-021-12, PS000001,  OUT_FOR_DELIVERY, 2, RETURNED after attempt 3",
            "TC-021-13, PS00001,   OUT_FOR_DELIVERY, 0, Invalid tracking number format",
            "TC-021-14, PS0000001, OUT_FOR_DELIVERY, 0, Invalid tracking number format"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(
                String id, String trackingNumber, ShipmentStatus status, int earlierAttempts, String expected) {
            assertEquals(expected, failWith(trackingNumber, status, earlierAttempts));
        }
    }

    @Nested
    @DisplayName("Table 21-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1}, {2}, {3} earlier attempts")
        @CsvSource({
            "TC-021-15, PS000001, OUT_FOR_DELIVERY, 0, IN_TRANSIT after attempt 1",
            "TC-021-16, PS000001, OUT_FOR_DELIVERY, 2, RETURNED after attempt 3",
            "TC-021-17, PS000001, IN_TRANSIT,       0, Shipment is not out for delivery"
        })
        void executesEveryStatement(
                String id, String trackingNumber, ShipmentStatus status, int earlierAttempts, String expected) {
            assertEquals(expected, failWith(trackingNumber, status, earlierAttempts));
        }
    }

    @Nested
    @DisplayName("Table 21-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1}, {2}, {3} earlier attempts")
        @CsvSource({
            "TC-021-18, PS000001, DELIVERED,        0, Shipment is not out for delivery",
            "TC-021-19, PS000001, OUT_FOR_DELIVERY, 1, IN_TRANSIT after attempt 2",
            "TC-021-20, PS000001, OUT_FOR_DELIVERY, 2, RETURNED after attempt 3"
        })
        void takesEveryDecisionOutcome(
                String id, String trackingNumber, ShipmentStatus status, int earlierAttempts, String expected) {
            assertEquals(expected, failWith(trackingNumber, status, earlierAttempts));
        }
    }

    /**
     * Returns the new status and attempt number or the error message, and checks what was saved: the change
     * with its history entry, or the old data after an error.
     */
    private String failWith(String trackingNumber, ShipmentStatus status, int earlierAttempts) {
        shipmentDao.recordFailedAttempt(original.id(), earlierAttempts, status);
        List<Object> before = savedState();
        try {
            Shipment changed = tracking.recordFailedAttempt(trackingNumber);
            assertEquals(changed, savedShipment());
            StatusHistoryEntry change = savedHistory().get(savedHistory().size() - 1);
            assertEquals(new StatusHistoryEntry(original.id(), status, changed.status(), NOW), change);
            return changed.status() + " after attempt " + changed.failedAttempts();
        } catch (ValidationException | NotFoundException | BusinessRuleException error) {
            assertEquals(before, savedState());
            return error.getMessage();
        }
    }
}
