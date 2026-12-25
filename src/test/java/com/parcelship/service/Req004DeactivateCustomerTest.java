package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.model.Customer;
import com.parcelship.model.CustomerStatus;
import com.parcelship.model.Parcel;
import com.parcelship.model.ServiceType;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.validation.ContactValidator;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Requirement 4. Each group matches one table of the test document, and each row has the same test case ID.
 * The situation is "no shipments", "inactive", or the status of the one shipment that customer 1 has.
 */
@DisplayName("REQ-004: Deactivate Customer")
class Req004DeactivateCustomerTest {

    private static final long SARA_ID = 1;

    @TempDir
    Path folder;

    private Database database;
    private SqliteCustomerDao customerDao;
    private SqliteShipmentDao shipmentDao;
    private CustomerService customers;

    @BeforeEach
    void setUp() {
        database = new Database(folder.resolve("test.db"));
        customerDao = new SqliteCustomerDao(database);
        shipmentDao = new SqliteShipmentDao(database);
        customers = new CustomerService(customerDao, shipmentDao,
                new ContactValidator(), Clock.systemDefaultZone());
        customers.register("Sara Ali", "0791234567", "Amman, Jubaiha");
        customers.register("Omar Saleh", "0780000000", "Irbid center");
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Nested
    @DisplayName("Table 4-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: customer {1}, {2}")
        @CsvSource({
            "TC-004-01, 1,  no shipments,     Deactivated",
            "TC-004-02, 1,  DELIVERED,        Deactivated",
            "TC-004-03, 1,  RETURNED,         Deactivated",
            "TC-004-04, 1,  CANCELLED,        Deactivated",
            "TC-004-05, 1,  CREATED,          Customer has active shipments",
            "TC-004-06, 1,  IN_TRANSIT,       Customer has active shipments",
            "TC-004-07, 1,  OUT_FOR_DELIVERY, Customer has active shipments",
            "TC-004-08, 1,  inactive,         Customer is already inactive",
            "TC-004-09, 99, no shipments,     Customer not found"
        })
        void checksOneValueFromEachPartition(String id, long customerId, String situation, String expected) {
            assertEquals(expected, deactivate(customerId, situation));
        }
    }

    @Nested
    @DisplayName("Table 4-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: customer {1}, {2}")
        @CsvSource({
            "TC-004-10, 1, DELIVERED,    Deactivated",
            "TC-004-11, 1, CREATED,      Customer has active shipments",
            "TC-004-12, 0, no shipments, Customer not found",
            "TC-004-13, 1, no shipments, Deactivated",
            "TC-004-14, 2, no shipments, Deactivated",
            "TC-004-15, 3, no shipments, Customer not found"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(
                String id, long customerId, String situation, String expected) {
            assertEquals(expected, deactivate(customerId, situation));
        }
    }

    @Nested
    @DisplayName("Table 4-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: customer {1}, {2}")
        @CsvSource({
            "TC-004-16, 1,  no shipments, Deactivated",
            "TC-004-17, 1,  inactive,     Customer is already inactive",
            "TC-004-18, 1,  CREATED,      Customer has active shipments",
            "TC-004-19, 99, no shipments, Customer not found"
        })
        void executesEveryStatement(String id, long customerId, String situation, String expected) {
            assertEquals(expected, deactivate(customerId, situation));
        }
    }

    @Nested
    @DisplayName("Table 4-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: customer {1}, {2}")
        @CsvSource({
            "TC-004-20, 99, no shipments,     Customer not found",
            "TC-004-21, 1,  inactive,         Customer is already inactive",
            "TC-004-22, 1,  OUT_FOR_DELIVERY, Customer has active shipments",
            "TC-004-23, 1,  RETURNED,         Deactivated"
        })
        void takesEveryDecisionOutcome(String id, long customerId, String situation, String expected) {
            assertEquals(expected, deactivate(customerId, situation));
        }
    }

    /** Returns "Deactivated" or the error message, and checks the status that is saved in the database. */
    private String deactivate(long customerId, String situation) {
        prepareSara(situation);
        Optional<Customer> before = customerDao.findById(customerId);
        try {
            customers.deactivate(customerId);
        } catch (NotFoundException | BusinessRuleException error) {
            assertEquals(before, customerDao.findById(customerId));
            return error.getMessage();
        }
        assertEquals(CustomerStatus.INACTIVE, customerDao.findById(customerId).orElseThrow().status());
        return "Deactivated";
    }

    private void prepareSara(String situation) {
        if (situation.equals("inactive")) {
            customerDao.updateStatus(SARA_ID, CustomerStatus.INACTIVE);
        } else if (!situation.equals("no shipments")) {
            saveShipmentForSara(ShipmentStatus.valueOf(situation));
        }
    }

    private void saveShipmentForSara(ShipmentStatus status) {
        Parcel parcel = new Parcel(new BigDecimal("1.0"), 20, 20, 20);
        ShipmentRequest details = new ShipmentRequest(SARA_ID, "Lina Khaled", "0771234567", "Irbid center",
                parcel, 50, ServiceType.STANDARD, false, null);
        long id = shipmentDao.insert("PS000001", details, 0, new BigDecimal("2.00"), LocalDateTime.now());
        shipmentDao.updateStatus(id, status);
    }
}
