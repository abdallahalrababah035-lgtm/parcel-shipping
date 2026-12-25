package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertAll;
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
 * Requirement 20. Each group matches one table of the test document, and each row has the same test case ID.
 * PS000001 is OUT_FOR_DELIVERY. Each test changes one value and keeps valid values in the others.
 */
@DisplayName("REQ-020: Confirm Delivery")
class Req020ConfirmDeliveryTest extends ShipmentTestBase {

    private TrackingService tracking;
    private Shipment original;

    @BeforeEach
    void setUp() {
        tracking = new TrackingService(shipmentDao, historyDao, lookup, contactValidator, database, CLOCK);
        original = insertShipment(TRACKING_NUMBER, "3.50", NOW);
        shipmentDao.updateStatus(original.id(), ShipmentStatus.OUT_FOR_DELIVERY);
    }

    @Nested
    @DisplayName("Table 20-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-020-01, received by,     Omar Saleh, DELIVERED",
            "TC-020-02, status,          CREATED,    Shipment is not out for delivery",
            "TC-020-03, status,          IN_TRANSIT, Shipment is not out for delivery",
            "TC-020-04, status,          DELIVERED,  Shipment is not out for delivery",
            "TC-020-05, status,          RETURNED,   Shipment is not out for delivery",
            "TC-020-06, status,          CANCELLED,  Shipment is not out for delivery",
            "TC-020-07, received by,     Om,         Name must be between 3 and 50 characters",
            "TC-020-08, name length,     60,         Name must be between 3 and 50 characters",
            "TC-020-09, received by,     missing,    Name must be between 3 and 50 characters",
            "TC-020-10, tracking number, PS000099,   Shipment not found",
            "TC-020-11, tracking number, ABC,        Invalid tracking number format"
        })
        void checksOneValueFromEachPartition(String id, String field, String value, String expected) {
            assertEquals(expected, confirmWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 20-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-020-12, name length,     2,         Name must be between 3 and 50 characters",
            "TC-020-13, name length,     3,         DELIVERED",
            "TC-020-14, name length,     50,        DELIVERED",
            "TC-020-15, name length,     51,        Name must be between 3 and 50 characters",
            "TC-020-16, tracking number, PS00001,   Invalid tracking number format",
            "TC-020-17, tracking number, PS000001,  DELIVERED",
            "TC-020-18, tracking number, PS0000001, Invalid tracking number format"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String field, String value, String expected) {
            assertEquals(expected, confirmWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 20-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-020-19, received by, Omar Saleh, DELIVERED",
            "TC-020-20, status,      IN_TRANSIT, Shipment is not out for delivery"
        })
        void executesEveryStatement(String id, String field, String value, String expected) {
            assertEquals(expected, confirmWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 20-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-020-21, status,      CREATED,    Shipment is not out for delivery",
            "TC-020-22, received by, Omar Saleh, DELIVERED"
        })
        void takesEveryDecisionOutcome(String id, String field, String value, String expected) {
            assertEquals(expected, confirmWith(field, value));
        }
    }

    /**
     * Confirms the delivery with one changed value. Returns the new status or the error message, and checks
     * what was saved: the delivery details, or the old data after an error.
     */
    private String confirmWith(String field, String value) {
        if (field.equals("status")) {
            shipmentDao.updateStatus(original.id(), ShipmentStatus.valueOf(value));
        }
        List<Object> before = savedState();
        String trackingNumber = field.equals("tracking number") ? value : TRACKING_NUMBER;
        String receivedBy = nameFor(field, value);
        try {
            Shipment delivered = tracking.confirmDelivery(trackingNumber, receivedBy);
            checkDelivered(receivedBy);
            return delivered.status().name();
        } catch (ValidationException | NotFoundException | BusinessRuleException error) {
            assertEquals(before, savedState());
            return error.getMessage();
        }
    }

    private String nameFor(String field, String value) {
        if (field.equals("name length")) {
            return "x".repeat(Integer.parseInt(value));
        }
        return field.equals("received by") ? value : "Omar Saleh";
    }

    private void checkDelivered(String receivedBy) {
        Shipment saved = savedShipment();
        StatusHistoryEntry change = savedHistory().get(savedHistory().size() - 1);
        assertAll(
                () -> assertEquals(ShipmentStatus.DELIVERED, saved.status()),
                () -> assertEquals(receivedBy, saved.receivedBy()),
                () -> assertEquals(NOW, saved.deliveredAt()),
                () -> assertEquals(ShipmentStatus.OUT_FOR_DELIVERY, change.fromStatus()),
                () -> assertEquals(ShipmentStatus.DELIVERED, change.toStatus()));
    }
}
