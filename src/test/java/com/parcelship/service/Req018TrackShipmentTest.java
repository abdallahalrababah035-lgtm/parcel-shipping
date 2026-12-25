package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.model.StatusHistoryEntry;
import com.parcelship.model.TrackingInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 18. Each group matches one table of the test document, and each row has the same test case ID.
 * PS000001 is the only shipment. It is UNPAID, PAID, or DISPATCHED (paid and IN_TRANSIT).
 */
@DisplayName("REQ-018: Track Shipment")
class Req018TrackShipmentTest extends ShipmentTestBase {

    private TrackingService tracking;
    private Shipment original;

    @BeforeEach
    void setUp() {
        tracking = new TrackingService(shipmentDao, historyDao, lookup, contactValidator, database, CLOCK);
        original = insertShipment(TRACKING_NUMBER, "3.50", NOW);
    }

    @Nested
    @DisplayName("Table 18-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {2} ({1})")
        @CsvSource(nullValues = "missing", value = {
            "TC-018-01, UNPAID,     PS000001,       'CREATED, UNPAID, 1 status change'",
            "TC-018-02, PAID,       PS000001,       'CREATED, PAID, 1 status change'",
            "TC-018-03, DISPATCHED, PS000001,       'IN_TRANSIT, PAID, 2 status changes'",
            "TC-018-04, UNPAID,     '  PS000001  ', 'CREATED, UNPAID, 1 status change'",
            "TC-018-05, UNPAID,     PS000099,       Shipment not found",
            "TC-018-06, UNPAID,     AB000001,       Invalid tracking number format",
            "TC-018-07, UNPAID,     PS00A001,       Invalid tracking number format",
            "TC-018-08, UNPAID,     missing,        Invalid tracking number format"
        })
        void checksOneValueFromEachPartition(String id, String state, String trackingNumber, String expected) {
            assertEquals(expected, track(state, trackingNumber));
        }
    }

    @Nested
    @DisplayName("Table 18-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {2} ({1})")
        @CsvSource({
            "TC-018-09, UNPAID, PS00001,   Invalid tracking number format",
            "TC-018-10, UNPAID, PS000001,  'CREATED, UNPAID, 1 status change'",
            "TC-018-11, UNPAID, PS0000001, Invalid tracking number format",
            "TC-018-12, UNPAID, PS000000,  Shipment not found",
            "TC-018-13, UNPAID, PS000002,  Shipment not found"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String state, String trackingNumber, String expected) {
            assertEquals(expected, track(state, trackingNumber));
        }
    }

    @Nested
    @DisplayName("Table 18-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {2} ({1})")
        @CsvSource({
            "TC-018-14, UNPAID, PS000001, 'CREATED, UNPAID, 1 status change'",
            "TC-018-15, UNPAID, ABC,      Invalid tracking number format",
            "TC-018-16, UNPAID, PS000099, Shipment not found"
        })
        void executesEveryStatement(String id, String state, String trackingNumber, String expected) {
            assertEquals(expected, track(state, trackingNumber));
        }
    }

    @Nested
    @DisplayName("Table 18-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {2} ({1})")
        @CsvSource(nullValues = "missing", value = {
            "TC-018-17, UNPAID, missing,  Invalid tracking number format",
            "TC-018-18, UNPAID, PS000001, 'CREATED, UNPAID, 1 status change'"
        })
        void takesEveryDecisionOutcome(String id, String state, String trackingNumber, String expected) {
            assertEquals(expected, track(state, trackingNumber));
        }
    }

    /** Returns the status, the payment and the history size, or the error message. */
    private String track(String state, String trackingNumber) {
        prepareShipment(state);
        try {
            TrackingInfo info = tracking.track(trackingNumber);
            assertEquals(savedShipment(), info.shipment());
            assertEquals(savedHistory(), info.history());
            int changes = info.history().size();
            return info.shipment().status() + ", " + info.paymentStatus() + ", "
                    + changes + (changes == 1 ? " status change" : " status changes");
        } catch (ValidationException | NotFoundException error) {
            return error.getMessage();
        }
    }

    private void prepareShipment(String state) {
        if (!state.equals("UNPAID")) {
            insertPayment(original, NOW);
        }
        if (state.equals("DISPATCHED")) {
            shipmentDao.updateStatus(original.id(), ShipmentStatus.IN_TRANSIT);
            historyDao.insert(new StatusHistoryEntry(
                    original.id(), ShipmentStatus.CREATED, ShipmentStatus.IN_TRANSIT, NOW));
        }
    }
}
