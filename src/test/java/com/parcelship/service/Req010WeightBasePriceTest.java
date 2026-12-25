package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.ValidationException;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Requirement 10. Each group matches one table of the test document, and each row has the same test case ID. */
@DisplayName("REQ-010: Calculate Weight Base Price")
class Req010WeightBasePriceTest {

    private PricingService pricing;

    @BeforeEach
    void setUp() {
        pricing = new PricingService(new ParcelValidator());
    }

    @Nested
    @DisplayName("Table 10-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} kg")
        @CsvSource(nullValues = "missing", value = {
            "TC-010-01, 0.5,     2.00",
            "TC-010-02, 3.0,     3.50",
            "TC-010-03, 10.0,    6.00",
            "TC-010-04, 20.0,    10.00",
            "TC-010-05, -2.0,    Weight must be between 0.1 and 30.0 kg",
            "TC-010-06, 45.0,    Weight must be between 0.1 and 30.0 kg",
            "TC-010-07, 3.25,    Weight must have at most one decimal place",
            "TC-010-08, missing, Weight must be between 0.1 and 30.0 kg"
        })
        void checksOneValueFromEachPartition(String id, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(weight));
        }
    }

    @Nested
    @DisplayName("Table 10-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} kg")
        @CsvSource({
            "TC-010-09, 0.0,  Weight must be between 0.1 and 30.0 kg",
            "TC-010-10, 0.1,  2.00",
            "TC-010-11, 1.0,  2.00",
            "TC-010-12, 1.1,  3.50",
            "TC-010-13, 5.0,  3.50",
            "TC-010-14, 5.1,  6.00",
            "TC-010-15, 15.0, 6.00",
            "TC-010-16, 15.1, 10.00",
            "TC-010-17, 30.0, 10.00",
            "TC-010-18, 30.1, Weight must be between 0.1 and 30.0 kg"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(weight));
        }
    }

    @Nested
    @DisplayName("Table 10-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} kg")
        @CsvSource({
            "TC-010-19, 0.5,  2.00",
            "TC-010-20, 3.0,  3.50",
            "TC-010-21, 10.0, 6.00",
            "TC-010-22, 20.0, 10.00"
        })
        void executesEveryStatement(String id, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(weight));
        }
    }

    @Nested
    @DisplayName("Table 10-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} kg")
        @CsvSource({
            "TC-010-23, 1.0,  2.00",
            "TC-010-24, 5.0,  3.50",
            "TC-010-25, 15.0, 6.00",
            "TC-010-26, 15.1, 10.00"
        })
        void takesEveryDecisionOutcome(String id, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(weight));
        }
    }

    /** Returns the base price in JOD or the error message, exactly as written in the test tables. */
    private String resultFor(BigDecimal weight) {
        try {
            return pricing.basePrice(weight).toString();
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
