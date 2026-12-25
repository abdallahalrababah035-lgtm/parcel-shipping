package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Customer;
import com.parcelship.validation.ContactValidator;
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
 * Requirement 1. Each group matches one table of the test document, and each row has the same test case ID.
 * Every test changes one field and keeps valid values in the other two.
 */
@DisplayName("REQ-001: Register Customer")
class Req001RegisterCustomerTest {

    private static final String VALID_NAME = "Sara Ali";
    private static final String VALID_PHONE = "0791234567";
    private static final String VALID_ADDRESS = "Amman, Jubaiha";
    private static final String REGISTERED_PHONE = "0780000000";

    @TempDir
    Path folder;

    private Database database;
    private CustomerService customers;

    @BeforeEach
    void setUp() {
        database = new Database(folder.resolve("test.db"));
        customers = new CustomerService(new SqliteCustomerDao(database), new SqliteShipmentDao(database),
                new ContactValidator(), Clock.systemDefaultZone());
        customers.register("Omar Saleh", REGISTERED_PHONE, "Irbid center");
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Nested
    @DisplayName("Table 1-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-001-01, name,    Sara Ali,       Saved as ACTIVE",
            "TC-001-02, name,    A,              Name must be between 3 and 50 characters",
            "TC-001-03, name,    60 letters,     Name must be between 3 and 50 characters",
            "TC-001-04, name,    missing,        Name must be between 3 and 50 characters",
            "TC-001-05, phone,   07912,          Phone must be 10 digits and start with 07",
            "TC-001-06, phone,   0791234567890,  Phone must be 10 digits and start with 07",
            "TC-001-07, phone,   0691234567,     Phone must be 10 digits and start with 07",
            "TC-001-08, phone,   07912abc67,     Phone must be 10 digits and start with 07",
            "TC-001-09, phone,   missing,        Phone must be 10 digits and start with 07",
            "TC-001-10, phone,   0780000000,     Phone number already exists",
            "TC-001-11, address, Irb,            Address must be between 5 and 100 characters",
            "TC-001-12, address, 150 letters,    Address must be between 5 and 100 characters",
            "TC-001-13, address, missing,        Address must be between 5 and 100 characters"
        })
        void checksOneValueFromEachPartition(String id, String field, String value, String expected) {
            assertEquals(expected, registerWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 1-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-001-14, name,    2 letters,    Name must be between 3 and 50 characters",
            "TC-001-15, name,    3 letters,    Saved as ACTIVE",
            "TC-001-16, name,    50 letters,   Saved as ACTIVE",
            "TC-001-17, name,    51 letters,   Name must be between 3 and 50 characters",
            "TC-001-18, phone,   079123456,    Phone must be 10 digits and start with 07",
            "TC-001-19, phone,   0791234567,   Saved as ACTIVE",
            "TC-001-20, phone,   07912345678,  Phone must be 10 digits and start with 07",
            "TC-001-21, address, 4 letters,    Address must be between 5 and 100 characters",
            "TC-001-22, address, 5 letters,    Saved as ACTIVE",
            "TC-001-23, address, 100 letters,  Saved as ACTIVE",
            "TC-001-24, address, 101 letters,  Address must be between 5 and 100 characters"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String field, String value, String expected) {
            assertEquals(expected, registerWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 1-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-001-25, name,  Sara Ali,    Saved as ACTIVE",
            "TC-001-26, name,  A,           Name must be between 3 and 50 characters",
            "TC-001-27, phone, 07912,       Phone must be 10 digits and start with 07",
            "TC-001-28, phone, 0780000000,  Phone number already exists"
        })
        void executesEveryStatement(String id, String field, String value, String expected) {
            assertEquals(expected, registerWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 1-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-001-29, name,  missing,     Name must be between 3 and 50 characters",
            "TC-001-30, name,  60 letters,  Name must be between 3 and 50 characters",
            "TC-001-31, phone, 07912,       Phone must be 10 digits and start with 07",
            "TC-001-32, phone, 0780000000,  Phone number already exists",
            "TC-001-33, name,  Sara Ali,    Saved as ACTIVE"
        })
        void takesEveryDecisionOutcome(String id, String field, String value, String expected) {
            assertEquals(expected, registerWith(field, value));
        }
    }

    /** Registers a customer with one changed field. Returns the saved status or the error message. */
    private String registerWith(String field, String value) {
        String text = expand(value);
        String name = field.equals("name") ? text : VALID_NAME;
        String phone = field.equals("phone") ? text : VALID_PHONE;
        String address = field.equals("address") ? text : VALID_ADDRESS;
        try {
            Customer customer = customers.register(name, phone, address);
            return "Saved as " + customer.status();
        } catch (ValidationException | BusinessRuleException error) {
            return error.getMessage();
        }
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
