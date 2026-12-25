package com.parcelship.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.ValidationException;
import com.parcelship.model.Parcel;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Requirement 7. Each group matches one table of the test document, and each row has the same test case ID. */
@DisplayName("REQ-007: Validate Parcel Dimensions")
class Req007ValidateDimensionsTest {

    private static final BigDecimal ANY_WEIGHT = new BigDecimal("1.0");

    private ParcelValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ParcelValidator();
    }

    @Nested
    @DisplayName("Table 7-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} x {2} x {3} cm")
        @CsvSource({
            "TC-007-01, 30,  20,  10,  Accepted",
            "TC-007-02, -5,  20,  20,  Length must be between 1 and 150 cm",
            "TC-007-03, 200, 20,  20,  Length must be between 1 and 150 cm",
            "TC-007-04, 20,  -5,  20,  Width must be between 1 and 150 cm",
            "TC-007-05, 20,  200, 20,  Width must be between 1 and 150 cm",
            "TC-007-06, 20,  20,  -5,  Height must be between 1 and 150 cm",
            "TC-007-07, 20,  20,  200, Height must be between 1 and 150 cm",
            "TC-007-08, 140, 140, 140, Sum of dimensions must not exceed 300 cm"
        })
        void checksOneValueFromEachPartition(String id, int length, int width, int height, String expected) {
            assertEquals(expected, resultFor(length, width, height));
        }
    }

    @Nested
    @DisplayName("Table 7-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} x {2} x {3} cm")
        @CsvSource({
            "TC-007-10, 0,   20,  20,  Length must be between 1 and 150 cm",
            "TC-007-11, 1,   20,  20,  Accepted",
            "TC-007-12, 150, 20,  20,  Accepted",
            "TC-007-13, 151, 20,  20,  Length must be between 1 and 150 cm",
            "TC-007-14, 20,  0,   20,  Width must be between 1 and 150 cm",
            "TC-007-15, 20,  1,   20,  Accepted",
            "TC-007-16, 20,  150, 20,  Accepted",
            "TC-007-17, 20,  151, 20,  Width must be between 1 and 150 cm",
            "TC-007-18, 20,  20,  0,   Height must be between 1 and 150 cm",
            "TC-007-19, 20,  20,  1,   Accepted",
            "TC-007-20, 20,  20,  150, Accepted",
            "TC-007-21, 20,  20,  151, Height must be between 1 and 150 cm",
            "TC-007-22, 150, 100, 50,  Accepted",
            "TC-007-23, 150, 100, 51,  Sum of dimensions must not exceed 300 cm"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(
                String id, int length, int width, int height, String expected) {
            assertEquals(expected, resultFor(length, width, height));
        }
    }

    @Nested
    @DisplayName("Table 7-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} x {2} x {3} cm")
        @CsvSource({
            "TC-007-24, 30,  20,  10,  Accepted",
            "TC-007-25, 200, 20,  20,  Length must be between 1 and 150 cm",
            "TC-007-26, 140, 140, 140, Sum of dimensions must not exceed 300 cm"
        })
        void executesEveryStatement(String id, int length, int width, int height, String expected) {
            assertEquals(expected, resultFor(length, width, height));
        }
    }

    @Nested
    @DisplayName("Table 7-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} x {2} x {3} cm")
        @CsvSource({
            "TC-007-27, 0,   20,  20,  Length must be between 1 and 150 cm",
            "TC-007-28, 20,  200, 20,  Width must be between 1 and 150 cm",
            "TC-007-29, 140, 140, 140, Sum of dimensions must not exceed 300 cm",
            "TC-007-30, 30,  20,  10,  Accepted"
        })
        void takesEveryDecisionOutcome(String id, int length, int width, int height, String expected) {
            assertEquals(expected, resultFor(length, width, height));
        }
    }

    /** Returns "Accepted" or the error message, exactly as written in the test tables. */
    private String resultFor(int length, int width, int height) {
        try {
            validator.validateDimensions(new Parcel(ANY_WEIGHT, length, width, height));
            return "Accepted";
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
