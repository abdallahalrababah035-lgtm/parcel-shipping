package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.ValidationException;
import com.parcelship.validation.ParcelValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Requirement 11. Each group matches one table of the test document, and each row has the same test case ID. */
@DisplayName("REQ-011: Calculate Distance Surcharge")
class Req011DistanceSurchargeTest {

    private PricingService pricing;

    @BeforeEach
    void setUp() {
        pricing = new PricingService(new ParcelValidator());
    }

    @Nested
    @DisplayName("Table 11-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} km")
        @CsvSource({
            "TC-011-01, 25,  0.00",
            "TC-011-02, 120, 2.00",
            "TC-011-03, 350, 4.00",
            "TC-011-04, -10, Distance must be between 1 and 500 km",
            "TC-011-05, 800, Distance must be between 1 and 500 km"
        })
        void checksOneValueFromEachPartition(String id, int distance, String expected) {
            assertEquals(expected, resultFor(distance));
        }
    }

    @Nested
    @DisplayName("Table 11-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} km")
        @CsvSource({
            "TC-011-06, 0,   Distance must be between 1 and 500 km",
            "TC-011-07, 1,   0.00",
            "TC-011-08, 50,  0.00",
            "TC-011-09, 51,  2.00",
            "TC-011-10, 200, 2.00",
            "TC-011-11, 201, 4.00",
            "TC-011-12, 500, 4.00",
            "TC-011-13, 501, Distance must be between 1 and 500 km"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, int distance, String expected) {
            assertEquals(expected, resultFor(distance));
        }
    }

    @Nested
    @DisplayName("Table 11-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} km")
        @CsvSource({
            "TC-011-14, 25,  0.00",
            "TC-011-15, 120, 2.00",
            "TC-011-16, 350, 4.00"
        })
        void executesEveryStatement(String id, int distance, String expected) {
            assertEquals(expected, resultFor(distance));
        }
    }

    @Nested
    @DisplayName("Table 11-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} km")
        @CsvSource({
            "TC-011-17, 50,  0.00",
            "TC-011-18, 200, 2.00",
            "TC-011-19, 201, 4.00"
        })
        void takesEveryDecisionOutcome(String id, int distance, String expected) {
            assertEquals(expected, resultFor(distance));
        }
    }

    /** Returns the surcharge in JOD or the error message, exactly as written in the test tables. */
    private String resultFor(int distance) {
        try {
            return pricing.distanceSurcharge(distance).toString();
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
