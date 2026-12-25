package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqlitePaymentDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.dao.sqlite.SqliteStatusHistoryDao;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Parcel;
import com.parcelship.model.Payment;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.model.StatusHistoryEntry;
import com.parcelship.validation.ContactValidator;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 9. Each group matches one table of the test document, and each row has the same test case ID.
 * Every test cancels the unpaid shipment PS000001, changes one value and keeps valid values in the others.
 */
@DisplayName("REQ-009: Cancel Shipment")
class Req009CancelShipmentTest {

    private static final String TRACKING_NUMBER = "PS000001";
    private static final String REASON = "Customer request";

    @TempDir
    Path folder;

    private Database database;
    private SqliteShipmentDao shipmentDao;
    private SqlitePaymentDao paymentDao;
    private SqliteStatusHistoryDao historyDao;
    private ShipmentService shipments;
    private Shipment original;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.systemDefaultZone();
        ContactValidator contactValidator = new ContactValidator();
        database = new Database(folder.resolve("test.db"));
        SqliteCustomerDao customerDao = new SqliteCustomerDao(database);
        shipmentDao = new SqliteShipmentDao(database);
        paymentDao = new SqlitePaymentDao(database);
        historyDao = new SqliteStatusHistoryDao(database);
        shipments = new ShipmentService(shipmentDao, customerDao, paymentDao, historyDao,
                new ShipmentLookup(shipmentDao, paymentDao), new PricingService(new ParcelValidator()),
                contactValidator, database, clock);
        CustomerService customers = new CustomerService(customerDao, shipmentDao, contactValidator, clock);
        customers.register("Sara Ali", "0791234567", "Amman, Jubaiha");
        Parcel parcel = new Parcel(new BigDecimal("1.1"), 20, 20, 20);
        original = shipments.create(new ShipmentRequest(1, "Lina Khaled", "0771234567", "Irbid center",
                parcel, 50, ServiceType.STANDARD, false, null));
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Nested
    @DisplayName("Table 9-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-009-01, payment,         PAID,             Cancelled with refund 3.50",
            "TC-009-02, payment,         UNPAID,           Cancelled with refund 0.00",
            "TC-009-03, tracking number, PS000099,         Shipment not found",
            "TC-009-04, tracking number, ABC,              Invalid tracking number format",
            "TC-009-05, status,          IN_TRANSIT,       Only a CREATED shipment can be cancelled",
            "TC-009-06, status,          OUT_FOR_DELIVERY, Only a CREATED shipment can be cancelled",
            "TC-009-07, status,          DELIVERED,        Only a CREATED shipment can be cancelled",
            "TC-009-08, status,          RETURNED,         Only a CREATED shipment can be cancelled",
            "TC-009-09, status,          CANCELLED,        Only a CREATED shipment can be cancelled",
            "TC-009-10, reason,          No,               Cancellation reason must be between 5 and 100 characters",
            "TC-009-11, reason length,   150,              Cancellation reason must be between 5 and 100 characters",
            "TC-009-12, reason,          missing,          Cancellation reason must be between 5 and 100 characters"
        })
        void checksOneValueFromEachPartition(String id, String field, String value, String expected) {
            assertEquals(expected, cancelWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 9-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-009-13, reason length,   4,         Cancellation reason must be between 5 and 100 characters",
            "TC-009-14, reason length,   5,         Cancelled with refund 0.00",
            "TC-009-15, reason length,   100,       Cancelled with refund 0.00",
            "TC-009-16, reason length,   101,       Cancellation reason must be between 5 and 100 characters",
            "TC-009-17, tracking number, PS00001,   Invalid tracking number format",
            "TC-009-18, tracking number, PS000001,  Cancelled with refund 0.00",
            "TC-009-19, tracking number, PS0000001, Invalid tracking number format"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String field, String value, String expected) {
            assertEquals(expected, cancelWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 9-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-009-20, payment, PAID,       Cancelled with refund 3.50",
            "TC-009-21, payment, UNPAID,     Cancelled with refund 0.00",
            "TC-009-22, status,  IN_TRANSIT, Only a CREATED shipment can be cancelled"
        })
        void executesEveryStatement(String id, String field, String value, String expected) {
            assertEquals(expected, cancelWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 9-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-009-23, status,  DELIVERED, Only a CREATED shipment can be cancelled",
            "TC-009-24, payment, PAID,      Cancelled with refund 3.50",
            "TC-009-25, payment, UNPAID,    Cancelled with refund 0.00"
        })
        void takesEveryDecisionOutcome(String id, String field, String value, String expected) {
            assertEquals(expected, cancelWith(field, value));
        }
    }

    /**
     * Cancels the shipment with one changed value. Returns the refund or the error message, and checks what
     * was saved: the cancelled shipment, or the old shipment after an error.
     */
    private String cancelWith(String field, String value) {
        prepareShipment(field, value);
        Shipment shipmentBefore = savedShipment();
        Optional<Payment> paymentBefore = savedPayment();
        List<StatusHistoryEntry> historyBefore = savedHistory();
        String trackingNumber = field.equals("tracking number") ? value : TRACKING_NUMBER;
        String reason = reasonFor(field, value);
        try {
            BigDecimal refund = shipments.cancel(trackingNumber, reason);
            checkCancelled(reason, historyBefore.size());
            return "Cancelled with refund " + refund;
        } catch (ValidationException | NotFoundException | BusinessRuleException error) {
            assertEquals(shipmentBefore, savedShipment());
            assertEquals(paymentBefore, savedPayment());
            assertEquals(historyBefore, savedHistory());
            return error.getMessage();
        }
    }

    private void prepareShipment(String field, String value) {
        if (field.equals("status")) {
            shipmentDao.updateStatus(original.id(), ShipmentStatus.valueOf(value));
        }
        if (field.equals("payment") && value.equals("PAID")) {
            paymentDao.insert(original.id(), original.total(), original.total(), LocalDateTime.now());
        }
    }

    private String reasonFor(String field, String value) {
        if (field.equals("reason length")) {
            return "x".repeat(Integer.parseInt(value));
        }
        return field.equals("reason") ? value : REASON;
    }

    private void checkCancelled(String reason, int historySizeBefore) {
        assertEquals(ShipmentStatus.CANCELLED, savedShipment().status());
        assertEquals(reason, savedShipment().cancelReason());
        savedPayment().ifPresent(payment -> {
            assertEquals(PaymentStatus.REFUNDED, payment.status());
            assertNotNull(payment.refundedAt());
        });
        List<StatusHistoryEntry> history = savedHistory();
        assertEquals(historySizeBefore + 1, history.size());
        assertTrue(history.stream().anyMatch(entry ->
                entry.fromStatus() == ShipmentStatus.CREATED && entry.toStatus() == ShipmentStatus.CANCELLED));
    }

    private Shipment savedShipment() {
        return shipmentDao.findByTrackingNumber(TRACKING_NUMBER).orElseThrow();
    }

    private Optional<Payment> savedPayment() {
        return paymentDao.findByShipmentId(original.id());
    }

    private List<StatusHistoryEntry> savedHistory() {
        return historyDao.findByShipmentId(original.id());
    }
}
