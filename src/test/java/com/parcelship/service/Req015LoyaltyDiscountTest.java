package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.ValidationException;
import com.parcelship.validation.ParcelValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Requirement 15. Each group matches one table of the test document, and each row has the same test case ID. */
@DisplayName("REQ-015: Apply Loyalty Discount")
class Req015LoyaltyDiscountTest {

    private PricingService pricing;

    @BeforeEach
    void setUp() {
        pricing = new PricingService(new ParcelValidator());
    }

    @Nested
    @DisplayName("Table 15-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} delivered shipments")
        @CsvSource({
            "TC-015-01, 2,  0 percent",
            "TC-015-02, 7,  5 percent",
            "TC-015-03, 25, 10 percent",
            "TC-015-04, -3, Delivered shipments cannot be negative"
        })
        void checksOneValueFromEachPartition(String id, int deliveredShipments, String expected) {
            assertEquals(expected, resultFor(deliveredShipments));
        }
    }

    @Nested
    @DisplayName("Table 15-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} delivered shipments")
        @CsvSource({
            "TC-015-05, -1, Delivered shipments cannot be negative",
            "TC-015-06, 0,  0 percent",
            "TC-015-07, 4,  0 percent",
            "TC-015-08, 5,  5 percent",
            "TC-015-09, 9,  5 percent",
            "TC-015-10, 10, 10 percent"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, int deliveredShipments, String expected) {
            assertEquals(expected, resultFor(deliveredShipments));
        }
    }

    @Nested
    @DisplayName("Table 15-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} delivered shipments")
        @CsvSource({
            "TC-015-11, -3, Delivered shipments cannot be negative",
            "TC-015-12, 25, 10 percent",
            "TC-015-13, 7,  5 percent",
            "TC-015-14, 2,  0 percent"
        })
        void executesEveryStatement(String id, int deliveredShipments, String expected) {
            assertEquals(expected, resultFor(deliveredShipments));
        }
    }

    @Nested
    @DisplayName("Table 15-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} delivered shipments")
        @CsvSource({
            "TC-015-15, -1, Delivered shipments cannot be negative",
            "TC-015-16, 10, 10 percent",
            "TC-015-17, 9,  5 percent",
            "TC-015-18, 4,  0 percent"
        })
        void takesEveryDecisionOutcome(String id, int deliveredShipments, String expected) {
            assertEquals(expected, resultFor(deliveredShipments));
        }
    }

    /** Returns the discount or the error message, exactly as written in the test tables. */
    private String resultFor(int deliveredShipments) {
        try {
            return pricing.discountPercent(deliveredShipments) + " percent";
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
