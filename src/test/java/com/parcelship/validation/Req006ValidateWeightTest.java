package com.parcelship.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.ValidationException;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Requirement 6. Each group matches one table of the test document, and each row has the same test case ID. */
@DisplayName("REQ-006: Validate Parcel Weight")
class Req006ValidateWeightTest {

    private ParcelValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ParcelValidator();
    }

    @Nested
    @DisplayName("Table 6-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} kg")
        @CsvSource(nullValues = "missing", value = {
            "TC-006-01, 5.0,     Accepted",
            "TC-006-02, -2.0,    Weight must be between 0.1 and 30.0 kg",
            "TC-006-03, 45.0,    Weight must be between 0.1 and 30.0 kg",
            "TC-006-04, 5.25,    Weight must have at most one decimal place",
            "TC-006-05, missing, Weight must be between 0.1 and 30.0 kg"
        })
        void checksOneValueFromEachPartition(String id, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(weight));
        }
    }

    @Nested
    @DisplayName("Table 6-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} kg")
        @CsvSource({
            "TC-006-07, 0.0,  Weight must be between 0.1 and 30.0 kg",
            "TC-006-08, 0.1,  Accepted",
            "TC-006-09, 30.0, Accepted",
            "TC-006-10, 30.1, Weight must be between 0.1 and 30.0 kg"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(weight));
        }
    }

    @Nested
    @DisplayName("Table 6-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} kg")
        @CsvSource({
            "TC-006-11, 45.0, Weight must be between 0.1 and 30.0 kg",
            "TC-006-12, 5.25, Weight must have at most one decimal place",
            "TC-006-13, 5.0,  Accepted"
        })
        void executesEveryStatement(String id, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(weight));
        }
    }

    @Nested
    @DisplayName("Table 6-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} kg")
        @CsvSource(nullValues = "missing", value = {
            "TC-006-14, missing, Weight must be between 0.1 and 30.0 kg",
            "TC-006-15, 0.0,     Weight must be between 0.1 and 30.0 kg",
            "TC-006-16, 30.1,    Weight must be between 0.1 and 30.0 kg",
            "TC-006-17, 5.25,    Weight must have at most one decimal place",
            "TC-006-18, 5.0,     Accepted"
        })
        void takesEveryDecisionOutcome(String id, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(weight));
        }
    }

    /** Returns "Accepted" or the error message, exactly as written in the test tables. */
    private String resultFor(BigDecimal weight) {
        try {
            validator.validateWeight(weight);
            return "Accepted";
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
