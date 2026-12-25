package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqlitePaymentDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.dao.sqlite.SqliteStatusHistoryDao;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.CustomerStatus;
import com.parcelship.model.Parcel;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.validation.ContactValidator;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 8. Each group matches one table of the test document, and each row has the same test case ID.
 * Every test edits shipment PS000001, changes one value and keeps valid values in the others.
 */
@DisplayName("REQ-008: Edit Unpaid Shipment")
class Req008EditUnpaidShipmentTest {

    private static final String TRACKING_NUMBER = "PS000001";

    @TempDir
    Path folder;

    private Database database;
    private SqliteCustomerDao customerDao;
    private SqliteShipmentDao shipmentDao;
    private SqlitePaymentDao paymentDao;
    private ShipmentService shipments;
    private Shipment original;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.systemDefaultZone();
        ContactValidator contactValidator = new ContactValidator();
        database = new Database(folder.resolve("test.db"));
        customerDao = new SqliteCustomerDao(database);
        shipmentDao = new SqliteShipmentDao(database);
        paymentDao = new SqlitePaymentDao(database);
        shipments = new ShipmentService(shipmentDao, customerDao, paymentDao, new SqliteStatusHistoryDao(database),
                new ShipmentLookup(shipmentDao, paymentDao), new PricingService(new ParcelValidator()),
                contactValidator, database, clock);
        CustomerService customers = new CustomerService(customerDao, shipmentDao, contactValidator, clock);
        customers.register("Sara Ali", "0791234567", "Amman, Jubaiha");
        customers.register("Omar Saleh", "0780000000", "Zarqa center");
        customerDao.updateStatus(2, CustomerStatus.INACTIVE);
        original = shipments.create(requestWith("none", ""));
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Nested
    @DisplayName("Table 8-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-008-01, weight,          1.1,              Updated with total 3.50",
            "TC-008-02, name,            Huda Nasser,      Updated with total 2.00",
            "TC-008-03, tracking number, PS000099,         Shipment not found",
            "TC-008-04, tracking number, ABC,              Invalid tracking number format",
            "TC-008-05, payment,         PAID,             A paid shipment cannot be edited",
            "TC-008-06, status,          IN_TRANSIT,       Only a CREATED shipment can be edited",
            "TC-008-07, status,          OUT_FOR_DELIVERY, Only a CREATED shipment can be edited",
            "TC-008-08, status,          DELIVERED,        Only a CREATED shipment can be edited",
            "TC-008-09, status,          RETURNED,         Only a CREATED shipment can be edited",
            "TC-008-10, status,          CANCELLED,        Only a CREATED shipment can be edited",
            "TC-008-11, customer ID,     99,               Customer not found",
            "TC-008-12, customer ID,     2,                Customer is inactive",
            "TC-008-13, name,            A,                Name must be between 3 and 50 characters",
            "TC-008-14, phone,           07912,            Phone must be 10 digits and start with 07",
            "TC-008-15, address,         Irb,              Address must be between 5 and 100 characters",
            "TC-008-16, weight,          45.0,             Weight must be between 0.1 and 30.0 kg"
        })
        void checksOneValueFromEachPartition(String id, String field, String value, String expected) {
            assertEquals(expected, editWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 8-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-008-17, tracking number, PS00001,   Invalid tracking number format",
            "TC-008-18, tracking number, PS000001,  Updated with total 2.00",
            "TC-008-19, tracking number, PS0000001, Invalid tracking number format",
            "TC-008-20, tracking number, PS000000,  Shipment not found",
            "TC-008-21, tracking number, PS000002,  Shipment not found",
            "TC-008-22, weight,          0.0,       Weight must be between 0.1 and 30.0 kg",
            "TC-008-23, weight,          0.1,       Updated with total 2.00",
            "TC-008-24, weight,          30.0,      Updated with total 10.00",
            "TC-008-25, weight,          30.1,      Weight must be between 0.1 and 30.0 kg"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String field, String value, String expected) {
            assertEquals(expected, editWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 8-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-008-26, weight,  1.1,        Updated with total 3.50",
            "TC-008-27, status,  IN_TRANSIT, Only a CREATED shipment can be edited",
            "TC-008-28, payment, PAID,       A paid shipment cannot be edited"
        })
        void executesEveryStatement(String id, String field, String value, String expected) {
            assertEquals(expected, editWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 8-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-008-29, status,  DELIVERED,   Only a CREATED shipment can be edited",
            "TC-008-30, payment, PAID,        A paid shipment cannot be edited",
            "TC-008-31, name,    Huda Nasser, Updated with total 2.00"
        })
        void takesEveryDecisionOutcome(String id, String field, String value, String expected) {
            assertEquals(expected, editWith(field, value));
        }
    }

    /**
     * Edits the shipment with one changed value. Returns the new total or the error message, and checks what
     * was saved: the new details after an edit, or the old shipment after an error.
     */
    private String editWith(String field, String value) {
        prepareShipment(field, value);
        Shipment before = savedShipment();
        String trackingNumber = field.equals("tracking number") ? value : TRACKING_NUMBER;
        ShipmentRequest request = requestWith(field, value);
        try {
            Shipment edited = shipments.editUnpaid(trackingNumber, request);
            assertEquals(request, savedShipment().details());
            assertEquals(edited, savedShipment());
            return "Updated with total " + edited.total();
        } catch (ValidationException | NotFoundException | BusinessRuleException error) {
            assertEquals(before, savedShipment());
            return error.getMessage();
        }
    }

    private void prepareShipment(String field, String value) {
        if (field.equals("status")) {
            shipmentDao.updateStatus(original.id(), ShipmentStatus.valueOf(value));
        }
        if (field.equals("payment")) {
            paymentDao.insert(original.id(), original.total(), original.total(), LocalDateTime.now());
        }
    }

    private Shipment savedShipment() {
        return shipmentDao.findByTrackingNumber(TRACKING_NUMBER).orElseThrow();
    }

    private ShipmentRequest requestWith(String field, String value) {
        long customerId = field.equals("customer ID") ? Long.parseLong(value) : 1;
        String name = field.equals("name") ? value : "Lina Khaled";
        String phone = field.equals("phone") ? value : "0771234567";
        String address = field.equals("address") ? value : "Irbid center";
        String weight = field.equals("weight") ? value : "1.0";
        Parcel parcel = new Parcel(new BigDecimal(weight), 20, 20, 20);
        return new ShipmentRequest(customerId, name, phone, address, parcel, 50, ServiceType.STANDARD, false, null);
    }
}
