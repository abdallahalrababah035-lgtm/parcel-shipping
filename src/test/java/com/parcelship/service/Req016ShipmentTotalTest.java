package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.ValidationException;
import com.parcelship.model.Parcel;
import com.parcelship.model.PriceBreakdown;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 16. Each group matches one table of the test document, and each row has the same test case ID.
 * The length and the width are 50 cm in every test. A missing insured value means that there is no insurance.
 */
@DisplayName("REQ-016: Calculate Shipment Total")
class Req016ShipmentTotalTest extends ShipmentTestBase {

    private ShipmentService shipments;

    @BeforeEach
    void setUp() {
        shipments = new ShipmentService(shipmentDao, customerDao, paymentDao, historyDao, lookup,
                new PricingService(new ParcelValidator()), contactValidator, database, CLOCK);
    }

    @Nested
    @DisplayName("Table 16-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} kg, height {2}, {3} km, {4}, {5} delivered, insured {6}")
        @CsvSource(nullValues = "missing", value = {
            "TC-016-01, 1.0,  20,  50,  STANDARD, 0, missing, 2.00",
            "TC-016-02, 1.0,  20,  120, STANDARD, 0, missing, 4.00",
            "TC-016-03, 1.0,  80,  50,  STANDARD, 0, missing, 4.00",
            "TC-016-04, 1.0,  20,  50,  EXPRESS,  0, missing, 3.00",
            "TC-016-05, 1.0,  20,  50,  STANDARD, 0, 200.00,  6.00",
            "TC-016-06, 1.1,  20,  50,  STANDARD, 7, missing, 3.33",
            "TC-016-07, 5.1,  51,  201, EXPRESS,  5, 200.00,  21.10",
            "TC-016-08, 45.0, 20,  50,  STANDARD, 0, missing, Weight must be between 0.1 and 30.0 kg",
            "TC-016-09, 1.0,  200, 50,  STANDARD, 0, missing, Height must be between 1 and 150 cm",
            "TC-016-10, 1.0,  20,  800, STANDARD, 0, missing, Distance must be between 1 and 500 km",
            "TC-016-11, 1.0,  20,  50,  missing,  0, missing, Service type is required",
            "TC-016-12, 25.0, 20,  50,  EXPRESS,  0, missing, Express service is limited to 20.0 kg",
            "TC-016-13, 1.0,  20,  50,  STANDARD, 0, 5.00,    Declared value must be between 10.00 and 1000.00 JOD"
        })
        void checksOneValueFromEachPartition(
                String id, BigDecimal weight, int height, int distance, ServiceType service,
                int delivered, BigDecimal insuredValue, String expected) {
            assertEquals(expected, totalFor(weight, height, distance, service, delivered, insuredValue));
        }
    }

    @Nested
    @DisplayName("Table 16-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} kg, height {2}, {3} km, {4}, {5} delivered, insured {6}")
        @CsvSource({
            "TC-016-14, 1.0,  50,  50,  STANDARD, 4,  100.00,  3.00",
            "TC-016-15, 1.1,  50,  50,  STANDARD, 4,  100.00,  4.50",
            "TC-016-16, 1.0,  51,  50,  STANDARD, 4,  100.00,  5.00",
            "TC-016-17, 1.0,  50,  51,  STANDARD, 4,  100.00,  5.00",
            "TC-016-18, 1.0,  50,  50,  STANDARD, 5,  100.00,  2.90",
            "TC-016-19, 1.0,  50,  50,  STANDARD, 9,  100.00,  2.90",
            "TC-016-20, 1.0,  50,  50,  STANDARD, 10, 100.00,  2.80",
            "TC-016-21, 1.0,  50,  50,  STANDARD, 4,  100.01,  4.00",
            "TC-016-22, 20.0, 150, 500, EXPRESS,  0,  1000.00, 44.00",
            "TC-016-23, 20.1, 150, 500, EXPRESS,  0,  1000.00, Express service is limited to 20.0 kg"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(
                String id, BigDecimal weight, int height, int distance, ServiceType service,
                int delivered, BigDecimal insuredValue, String expected) {
            assertEquals(expected, totalFor(weight, height, distance, service, delivered, insuredValue));
        }
    }

    @Nested
    @DisplayName("Table 16-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} kg, height {2}, {3} km, {4}, {5} delivered, insured {6}")
        @CsvSource({
            "TC-016-24, 5.1, 51, 201, EXPRESS, 5, 200.00, 21.10"
        })
        void executesEveryStatement(
                String id, BigDecimal weight, int height, int distance, ServiceType service,
                int delivered, BigDecimal insuredValue, String expected) {
            assertEquals(expected, totalFor(weight, height, distance, service, delivered, insuredValue));
        }
    }

    @Nested
    @DisplayName("Table 16-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} kg, height {2}, {3} km, {4}, {5} delivered, insured {6}")
        @CsvSource(nullValues = "missing", value = {
            "TC-016-25, 1.0, 20, 50, STANDARD, 0, missing, 2.00"
        })
        void takesEveryDecisionOutcome(
                String id, BigDecimal weight, int height, int distance, ServiceType service,
                int delivered, BigDecimal insuredValue, String expected) {
            assertEquals(expected, totalFor(weight, height, distance, service, delivered, insuredValue));
        }
    }

    /** Returns the total in JOD or the error message, exactly as written in the test tables. */
    private String totalFor(BigDecimal weight, int height, int distance, ServiceType service,
            int delivered, BigDecimal insuredValue) {
        insertDeliveredShipments(delivered);
        Parcel parcel = new Parcel(weight, 50, 50, height);
        ShipmentRequest request = new ShipmentRequest(1, "Omar Saleh", "0781234567", "Irbid center",
                parcel, distance, service, insuredValue != null, insuredValue);
        try {
            PriceBreakdown price = shipments.quote(request);
            return price.total().toString();
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }

    private void insertDeliveredShipments(int count) {
        for (int number = 1; number <= count; number++) {
            Shipment shipment = insertShipment(String.format("PS%06d", number), "3.50", NOW);
            shipmentDao.markDelivered(shipment.id(), "Lina Khaled", NOW);
        }
    }
}
