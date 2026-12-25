package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.exception.ValidationException;
import com.parcelship.model.ServiceType;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 13. Each group matches one table of the test document, and each row has the same test case ID.
 * The price before the service type is 10.00 JOD in every test.
 */
@DisplayName("REQ-013: Apply Service Type")
class Req013ServiceTypeTest {

    private static final BigDecimal SUBTOTAL = new BigDecimal("10.00");

    private PricingService pricing;

    @BeforeEach
    void setUp() {
        pricing = new PricingService(new ParcelValidator());
    }

    @Nested
    @DisplayName("Table 13-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1}, {2} kg")
        @CsvSource(nullValues = "missing", value = {
            "TC-013-01, STANDARD, 5.0,  10.00",
            "TC-013-02, STANDARD, 25.0, 10.00",
            "TC-013-03, EXPRESS,  5.0,  15.00",
            "TC-013-04, EXPRESS,  25.0, Express service is limited to 20.0 kg",
            "TC-013-05, missing,  5.0,  Service type is required"
        })
        void checksOneValueFromEachPartition(String id, ServiceType service, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(service, weight));
        }
    }

    @Nested
    @DisplayName("Table 13-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1}, {2} kg")
        @CsvSource({
            "TC-013-06, EXPRESS,  0.1,  15.00",
            "TC-013-07, EXPRESS,  20.0, 15.00",
            "TC-013-08, EXPRESS,  20.1, Express service is limited to 20.0 kg",
            "TC-013-09, STANDARD, 30.0, 10.00"
        })
        void checksEachBoundary(String id, ServiceType service, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(service, weight));
        }
    }

    @Nested
    @DisplayName("Table 13-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1}, {2} kg")
        @CsvSource(nullValues = "missing", value = {
            "TC-013-10, missing,  5.0,  Service type is required",
            "TC-013-11, STANDARD, 5.0,  10.00",
            "TC-013-12, EXPRESS,  25.0, Express service is limited to 20.0 kg",
            "TC-013-13, EXPRESS,  5.0,  15.00"
        })
        void executesEveryStatement(String id, ServiceType service, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(service, weight));
        }
    }

    @Nested
    @DisplayName("Table 13-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1}, {2} kg")
        @CsvSource(nullValues = "missing", value = {
            "TC-013-14, missing,  5.0,  Service type is required",
            "TC-013-15, STANDARD, 20.1, 10.00",
            "TC-013-16, EXPRESS,  20.1, Express service is limited to 20.0 kg",
            "TC-013-17, EXPRESS,  20.0, 15.00"
        })
        void takesEveryDecisionOutcome(String id, ServiceType service, BigDecimal weight, String expected) {
            assertEquals(expected, resultFor(service, weight));
        }
    }

    /** Returns the new price in JOD or the error message, exactly as written in the test tables. */
    private String resultFor(ServiceType service, BigDecimal weight) {
        try {
            return pricing.applyServiceType(service, weight, SUBTOTAL).toString();
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
