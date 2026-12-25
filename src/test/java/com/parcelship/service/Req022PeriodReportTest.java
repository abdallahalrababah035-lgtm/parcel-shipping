package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.dao.sqlite.SqliteReportDao;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.PeriodReport;
import com.parcelship.model.Shipment;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 22. Each group matches one table of the test document, and each row has the same test case ID.
 * Today is 2026-12-31 in every test.
 */
@DisplayName("REQ-022: Generate Period Report")
class Req022PeriodReportTest extends ShipmentTestBase {

    private static final LocalDateTime FIRST_DAY = LocalDateTime.of(2026, 12, 1, 0, 0);

    private ReportService reports;

    @BeforeEach
    void setUp() {
        reports = new ReportService(new SqliteReportDao(database), CLOCK);
        Shipment delivered = insertShipment("PS000001", "10.00", FIRST_DAY);
        insertPayment(delivered, FIRST_DAY);
        shipmentDao.markDelivered(delivered.id(), "Lina Khaled", LocalDateTime.of(2026, 12, 15, 12, 0));
        Shipment refunded = insertShipment("PS000002", "5.00", FIRST_DAY);
        insertPayment(refunded, FIRST_DAY);
        shipmentDao.cancel(refunded.id(), "Customer request");
        paymentDao.markRefunded(refunded.id(), FIRST_DAY);
        insertShipment("PS000003", "3.50", NOW);
    }

    @Nested
    @DisplayName("Table 22-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} to {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-022-01, 2026-12-01, 2026-12-31, '3 created, 1 delivered, 10.00 JOD'",
            "TC-022-02, 2026-12-05, 2026-12-10, '0 created, 0 delivered, 0.00 JOD'",
            "TC-022-03, 2026-12-20, 2026-12-10, Start date must not be after end date",
            "TC-022-04, 2026-12-20, 2027-01-10, End date must not be in the future",
            "TC-022-05, 2026-10-01, 2026-12-31, Period must not exceed 31 days",
            "TC-022-06, missing,    2026-12-31, Both dates are required",
            "TC-022-07, 2026-12-01, missing,    Both dates are required"
        })
        void checksOneValueFromEachPartition(String id, LocalDate from, LocalDate to, String expected) {
            assertEquals(expected, reportFor(from, to));
        }
    }

    @Nested
    @DisplayName("Table 22-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} to {2}")
        @CsvSource({
            "TC-022-08, 2026-12-15, 2026-12-15, '0 created, 1 delivered, 0.00 JOD'",
            "TC-022-09, 2026-12-16, 2026-12-15, Start date must not be after end date",
            "TC-022-10, 2026-12-15, 2026-12-31, '1 created, 1 delivered, 0.00 JOD'",
            "TC-022-11, 2026-12-15, 2027-01-01, End date must not be in the future",
            "TC-022-12, 2026-12-01, 2026-12-31, '3 created, 1 delivered, 10.00 JOD'",
            "TC-022-13, 2026-11-30, 2026-12-31, Period must not exceed 31 days",
            "TC-022-14, 2026-12-02, 2026-12-31, '1 created, 1 delivered, 0.00 JOD'",
            "TC-022-15, 2026-12-01, 2026-12-30, '2 created, 1 delivered, 10.00 JOD'"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, LocalDate from, LocalDate to, String expected) {
            assertEquals(expected, reportFor(from, to));
        }
    }

    @Nested
    @DisplayName("Table 22-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} to {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-022-16, 2026-12-01, 2026-12-31, '3 created, 1 delivered, 10.00 JOD'",
            "TC-022-17, missing,    2026-12-31, Both dates are required",
            "TC-022-18, 2026-12-20, 2026-12-10, Start date must not be after end date",
            "TC-022-19, 2026-12-20, 2027-01-10, End date must not be in the future",
            "TC-022-20, 2026-10-01, 2026-12-31, Period must not exceed 31 days"
        })
        void executesEveryStatement(String id, LocalDate from, LocalDate to, String expected) {
            assertEquals(expected, reportFor(from, to));
        }
    }

    @Nested
    @DisplayName("Table 22-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} to {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-022-21, missing,    2026-12-31, Both dates are required",
            "TC-022-22, 2026-12-01, missing,    Both dates are required",
            "TC-022-23, 2026-12-16, 2026-12-15, Start date must not be after end date",
            "TC-022-24, 2026-12-15, 2027-01-01, End date must not be in the future",
            "TC-022-25, 2026-11-30, 2026-12-31, Period must not exceed 31 days",
            "TC-022-26, 2026-12-01, 2026-12-31, '3 created, 1 delivered, 10.00 JOD'"
        })
        void takesEveryDecisionOutcome(String id, LocalDate from, LocalDate to, String expected) {
            assertEquals(expected, reportFor(from, to));
        }
    }

    /** Returns the report totals or the error message, exactly as written in the test tables. */
    private String reportFor(LocalDate from, LocalDate to) {
        try {
            PeriodReport report = reports.generate(from, to);
            assertAll(
                    () -> assertEquals(from, report.fromDate()),
                    () -> assertEquals(to, report.toDate()));
            return report.createdShipments() + " created, " + report.deliveredShipments() + " delivered, "
                    + report.revenue() + " JOD";
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }
}
