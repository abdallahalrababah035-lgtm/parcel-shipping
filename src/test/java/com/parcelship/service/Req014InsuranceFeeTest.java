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

/** Requirement 14. Each group matches one table of the test document, and each row has the same test case ID. */
@DisplayName("REQ-014: Calculate Insurance Fee")
class Req014InsuranceFeeTest {

    private PricingService pricing;

    @BeforeEach
    void setUp() {
        pricing = new PricingService(new ParcelValidator());
    }

    @Nested
    @DisplayName("Table 14-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: insured = {1}, value = {2} JOD")
        @CsvSource(nullValues = "missing", value = {
            "TC-014-01, false, missing, 0.00",
            "TC-014-02, true,  50.00,   1.00",
            "TC-014-03, true,  200.00,  4.00",
            "TC-014-04, true,  5.00,    Declared value must be between 10.00 and 1000.00 JOD",
            "TC-014-05, true,  1500.00, Declared value must be between 10.00 and 1000.00 JOD",
            "TC-014-06, true,  50.255,  Declared value must have at most two decimal places",
            "TC-014-07, true,  missing, Declared value must be between 10.00 and 1000.00 JOD"
        })
        void checksOneValueFromEachPartition(String id, boolean insured, BigDecimal value, String expected) {
            assertEquals(expected, resultFor(insured, value));
        }
    }

    @Nested
    @DisplayName("Table 14-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: insured = {1}, value = {2} JOD")
        @CsvSource({
            "TC-014-08, true, 9.99,    Declared value must be between 10.00 and 1000.00 JOD",
            "TC-014-09, true, 10.00,   1.00",
            "TC-014-10, true, 100.00,  1.00",
            "TC-014-11, true, 100.01,  2.00",
            "TC-014-12, true, 1000.00, 20.00",
            "TC-014-13, true, 1000.01, Declared value must be between 10.00 and 1000.00 JOD"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(
                String id, boolean insured, BigDecimal value, String expected) {
            assertEquals(expected, resultFor(insured, value));
        }
    }

    @Nested
    @DisplayName("Table 14-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: insured = {1}, value = {2} JOD")
        @CsvSource(nullValues = "missing", value = {
            "TC-014-14, false, missing, 0.00",
            "TC-014-15, true,  50.00,   1.00",
            "TC-014-16, true,  200.00,  4.00",
            "TC-014-17, true,  5.00,    Declared value must be between 10.00 and 1000.00 JOD",
            "TC-014-18, true,  50.255,  Declared value must have at most two decimal places"
        })
        void executesEveryStatement(String id, boolean insured, BigDecimal value, String expected) {
            assertEquals(expected, resultFor(insured, value));
        }
    }

    @Nested
    @DisplayName("Table 14-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: insured = {1}, value = {2} JOD")
        @CsvSource(nullValues = "missing", value = {
            "TC-014-19, false, missing, 0.00",
            "TC-014-20, true,  100.00,  1.00",
            "TC-014-21, true,  100.01,  2.00",
            "TC-014-22, true,  9.99,    Declared value must be between 10.00 and 1000.00 JOD",
            "TC-014-23, true,  50.255,  Declared value must have at most two decimal places"
        })
        void takesEveryDecisionOutcome(String id, boolean insured, BigDecimal value, String expected) {
            assertEquals(expected, resultFor(insured, value));
        }
    }

    /** Returns the insurance fee in JOD or the error message, exactly as written in the test tables. */
    private String resultFor(boolean insured, BigDecimal value) {
        try {
            return pricing.insuranceFee(insured, value).toString();
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
