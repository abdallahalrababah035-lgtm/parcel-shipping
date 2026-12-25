package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.ValidationException;
import com.parcelship.model.Parcel;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Requirement 12. Each group matches one table of the test document, and each row has the same test case ID. */
@DisplayName("REQ-012: Calculate Oversize Surcharge")
class Req012OversizeSurchargeTest {

    private PricingService pricing;

    @BeforeEach
    void setUp() {
        pricing = new PricingService(new ParcelValidator());
    }

    @Nested
    @DisplayName("Table 12-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} x {2} x {3} cm")
        @CsvSource({
            "TC-012-01, 30,  20,  10,  0.00",
            "TC-012-02, 100, 80,  20,  2.00",
            "TC-012-03, 140, 140, 140, Sum of dimensions must not exceed 300 cm",
            "TC-012-04, -5,  20,  20,  Length must be between 1 and 150 cm",
            "TC-012-05, 200, 20,  20,  Length must be between 1 and 150 cm"
        })
        void checksOneValueFromEachPartition(String id, int length, int width, int height, String expected) {
            assertEquals(expected, resultFor(length, width, height));
        }
    }

    @Nested
    @DisplayName("Table 12-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} x {2} x {3} cm")
        @CsvSource({
            "TC-012-06, 0,   1,   1,  Length must be between 1 and 150 cm",
            "TC-012-07, 1,   1,   1,  0.00",
            "TC-012-08, 60,  50,  40, 0.00",
            "TC-012-09, 60,  50,  41, 2.00",
            "TC-012-10, 150, 100, 50, 2.00",
            "TC-012-11, 150, 100, 51, Sum of dimensions must not exceed 300 cm"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(
                String id, int length, int width, int height, String expected) {
            assertEquals(expected, resultFor(length, width, height));
        }
    }

    @Nested
    @DisplayName("Table 12-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} x {2} x {3} cm")
        @CsvSource({
            "TC-012-12, 100, 80, 20, 2.00",
            "TC-012-13, 30,  20, 10, 0.00"
        })
        void executesEveryStatement(String id, int length, int width, int height, String expected) {
            assertEquals(expected, resultFor(length, width, height));
        }
    }

    @Nested
    @DisplayName("Table 12-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} x {2} x {3} cm")
        @CsvSource({
            "TC-012-14, 60, 50, 41, 2.00",
            "TC-012-15, 60, 50, 40, 0.00"
        })
        void takesEveryDecisionOutcome(String id, int length, int width, int height, String expected) {
            assertEquals(expected, resultFor(length, width, height));
        }
    }

    /** Returns the surcharge in JOD or the error message, exactly as written in the test tables. */
    private String resultFor(int length, int width, int height) {
        Parcel parcel = new Parcel(new BigDecimal("1.0"), length, width, height);
        try {
            return pricing.oversizeSurcharge(parcel).toString();
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
