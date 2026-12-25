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
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.validation.ContactValidator;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 5. Each group matches one table of the test document, and each row has the same test case ID.
 * Every test changes one value and keeps valid values in the others.
 */
@DisplayName("REQ-005: Create Shipment")
class Req005CreateShipmentTest {

    @TempDir
    Path folder;

    private Database database;
    private SqliteCustomerDao customerDao;
    private SqliteShipmentDao shipmentDao;
    private SqliteStatusHistoryDao historyDao;
    private ShipmentLookup lookup;
    private ShipmentService shipments;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.systemDefaultZone();
        ContactValidator contactValidator = new ContactValidator();
        database = new Database(folder.resolve("test.db"));
        customerDao = new SqliteCustomerDao(database);
        shipmentDao = new SqliteShipmentDao(database);
        historyDao = new SqliteStatusHistoryDao(database);
        SqlitePaymentDao paymentDao = new SqlitePaymentDao(database);
        lookup = new ShipmentLookup(shipmentDao, paymentDao);
        shipments = new ShipmentService(shipmentDao, customerDao, paymentDao, historyDao, lookup,
                new PricingService(new ParcelValidator()), contactValidator, database, clock);
        CustomerService customers = new CustomerService(customerDao, shipmentDao, contactValidator, clock);
        customers.register("Sara Ali", "0791234567", "Amman, Jubaiha");
        customers.register("Omar Saleh", "0780000000", "Zarqa center");
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Nested
    @DisplayName("Table 5-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-005-01, name,             Lina Khaled,    PS000001 saved as CREATED",
            "TC-005-02, earlier shipment, 1,              PS000002 saved as CREATED",
            "TC-005-03, customer ID,      99,             Customer not found",
            "TC-005-04, customer status,  INACTIVE,       Customer is inactive",
            "TC-005-05, name,             A,              Name must be between 3 and 50 characters",
            "TC-005-06, name,             60 letters,     Name must be between 3 and 50 characters",
            "TC-005-07, name,             missing,        Name must be between 3 and 50 characters",
            "TC-005-08, phone,            07912,          Phone must be 10 digits and start with 07",
            "TC-005-09, phone,            0791234567890,  Phone must be 10 digits and start with 07",
            "TC-005-10, phone,            0691234567,     Phone must be 10 digits and start with 07",
            "TC-005-11, phone,            07912abc67,     Phone must be 10 digits and start with 07",
            "TC-005-12, phone,            missing,        Phone must be 10 digits and start with 07",
            "TC-005-13, address,          Irb,            Address must be between 5 and 100 characters",
            "TC-005-14, address,          150 letters,    Address must be between 5 and 100 characters",
            "TC-005-15, address,          missing,        Address must be between 5 and 100 characters",
            "TC-005-16, weight,           45.0,           Weight must be between 0.1 and 30.0 kg"
        })
        void checksOneValueFromEachPartition(String id, String field, String value, String expected) {
            assertEquals(expected, createWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 5-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-005-17, name,        2 letters,    Name must be between 3 and 50 characters",
            "TC-005-18, name,        3 letters,    PS000001 saved as CREATED",
            "TC-005-19, name,        50 letters,   PS000001 saved as CREATED",
            "TC-005-20, name,        51 letters,   Name must be between 3 and 50 characters",
            "TC-005-21, phone,       077123456,    Phone must be 10 digits and start with 07",
            "TC-005-22, phone,       0771234567,   PS000001 saved as CREATED",
            "TC-005-23, phone,       07712345678,  Phone must be 10 digits and start with 07",
            "TC-005-24, address,     4 letters,    Address must be between 5 and 100 characters",
            "TC-005-25, address,     5 letters,    PS000001 saved as CREATED",
            "TC-005-26, address,     100 letters,  PS000001 saved as CREATED",
            "TC-005-27, address,     101 letters,  Address must be between 5 and 100 characters",
            "TC-005-28, customer ID, 0,            Customer not found",
            "TC-005-29, customer ID, 1,            PS000001 saved as CREATED",
            "TC-005-30, customer ID, 2,            PS000001 saved as CREATED",
            "TC-005-31, customer ID, 3,            Customer not found"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String field, String value, String expected) {
            assertEquals(expected, createWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 5-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-005-32, name,            Lina Khaled, PS000001 saved as CREATED",
            "TC-005-33, name,            A,           Name must be between 3 and 50 characters",
            "TC-005-34, phone,           07912,       Phone must be 10 digits and start with 07",
            "TC-005-35, customer ID,     99,          Customer not found",
            "TC-005-36, customer status, INACTIVE,    Customer is inactive"
        })
        void executesEveryStatement(String id, String field, String value, String expected) {
            assertEquals(expected, createWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 5-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-005-37, name,            missing,     Name must be between 3 and 50 characters",
            "TC-005-38, name,            60 letters,  Name must be between 3 and 50 characters",
            "TC-005-39, phone,           07912,       Phone must be 10 digits and start with 07",
            "TC-005-40, customer ID,     99,          Customer not found",
            "TC-005-41, customer status, INACTIVE,    Customer is inactive",
            "TC-005-42, name,            Lina Khaled, PS000001 saved as CREATED"
        })
        void takesEveryDecisionOutcome(String id, String field, String value, String expected) {
            assertEquals(expected, createWith(field, value));
        }
    }

    /** Creates a shipment with one changed value. Returns the saved shipment as text, or the error message. */
    private String createWith(String field, String value) {
        if (field.equals("customer status")) {
            customerDao.updateStatus(1, CustomerStatus.valueOf(value));
        }
        if (field.equals("earlier shipment")) {
            shipments.create(requestWith("name", "Lina Khaled"));
        }
        int savedBefore = shipmentDao.findAll().size();
        try {
            Shipment created = shipments.create(requestWith(field, expand(value)));
            checkSaved(created);
            return created.trackingNumber() + " saved as " + created.status();
        } catch (ValidationException | NotFoundException | BusinessRuleException error) {
            assertEquals(savedBefore, shipmentDao.findAll().size());
            return error.getMessage();
        }
    }

    private void checkSaved(Shipment created) {
        assertEquals(created, shipmentDao.findByTrackingNumber(created.trackingNumber()).orElseThrow());
        assertEquals(new BigDecimal("2.00"), created.total());
        assertEquals(PaymentStatus.UNPAID, lookup.paymentStatus(created));
        assertEquals(1, historyDao.findByShipmentId(created.id()).size());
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

    /** Turns "50 letters" into a text of 50 letters. Other values stay the same. */
    private String expand(String value) {
        if (value == null || !value.endsWith(" letters")) {
            return value;
        }
        int length = Integer.parseInt(value.replace(" letters", ""));
        return "a".repeat(length);
    }
}
