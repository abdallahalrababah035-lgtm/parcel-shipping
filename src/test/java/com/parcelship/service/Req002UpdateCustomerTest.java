package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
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
 * Requirement 2. Each group matches one table of the test document, and each row has the same test case ID.
 * Every test updates Sara, changes one field and keeps valid values in the others.
 */
@DisplayName("REQ-002: Update Customer")
class Req002UpdateCustomerTest {

    private static final String SARA_PHONE = "0791234567";
    private static final String OMAR_PHONE = "0780000000";
    private static final String NEW_NAME = "Sara Ahmad";
    private static final String NEW_ADDRESS = "Irbid center";

    @TempDir
    Path folder;

    private Database database;
    private SqliteCustomerDao customerDao;
    private CustomerService customers;
    private Customer sara;

    @BeforeEach
    void setUp() {
        database = new Database(folder.resolve("test.db"));
        customerDao = new SqliteCustomerDao(database);
        customers = new CustomerService(customerDao, new SqliteShipmentDao(database),
                new ContactValidator(), Clock.systemDefaultZone());
        customers.register("Omar Saleh", OMAR_PHONE, "Zarqa center");
        sara = customers.register("Sara Ali", SARA_PHONE, "Amman, Jubaiha");
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Nested
    @DisplayName("Table 2-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-002-01, name,    Sara Ahmad,     Updated",
            "TC-002-02, phone,   0791234567,     Updated",
            "TC-002-03, phone,   0771234567,     Updated",
            "TC-002-04, id,      99,             Customer not found",
            "TC-002-05, name,    A,              Name must be between 3 and 50 characters",
            "TC-002-06, name,    60 letters,     Name must be between 3 and 50 characters",
            "TC-002-07, name,    missing,        Name must be between 3 and 50 characters",
            "TC-002-08, phone,   07912,          Phone must be 10 digits and start with 07",
            "TC-002-09, phone,   0791234567890,  Phone must be 10 digits and start with 07",
            "TC-002-10, phone,   0691234567,     Phone must be 10 digits and start with 07",
            "TC-002-11, phone,   07912abc67,     Phone must be 10 digits and start with 07",
            "TC-002-12, phone,   missing,        Phone must be 10 digits and start with 07",
            "TC-002-13, phone,   0780000000,     Phone number already exists",
            "TC-002-14, address, Irb,            Address must be between 5 and 100 characters",
            "TC-002-15, address, 150 letters,    Address must be between 5 and 100 characters",
            "TC-002-16, address, missing,        Address must be between 5 and 100 characters"
        })
        void checksOneValueFromEachPartition(String id, String field, String value, String expected) {
            assertEquals(expected, updateWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 2-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-002-17, name,    2 letters,    Name must be between 3 and 50 characters",
            "TC-002-18, name,    3 letters,    Updated",
            "TC-002-19, name,    50 letters,   Updated",
            "TC-002-20, name,    51 letters,   Name must be between 3 and 50 characters",
            "TC-002-21, phone,   077123456,    Phone must be 10 digits and start with 07",
            "TC-002-22, phone,   0771234567,   Updated",
            "TC-002-23, phone,   07712345678,  Phone must be 10 digits and start with 07",
            "TC-002-24, address, 4 letters,    Address must be between 5 and 100 characters",
            "TC-002-25, address, 5 letters,    Updated",
            "TC-002-26, address, 100 letters,  Updated",
            "TC-002-27, address, 101 letters,  Address must be between 5 and 100 characters"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String field, String value, String expected) {
            assertEquals(expected, updateWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 2-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource({
            "TC-002-28, name,  Sara Ahmad,  Updated",
            "TC-002-29, id,    99,          Customer not found",
            "TC-002-30, name,  A,           Name must be between 3 and 50 characters",
            "TC-002-31, phone, 07912,       Phone must be 10 digits and start with 07",
            "TC-002-32, phone, 0780000000,  Phone number already exists"
        })
        void executesEveryStatement(String id, String field, String value, String expected) {
            assertEquals(expected, updateWith(field, value));
        }
    }

    @Nested
    @DisplayName("Table 2-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: {1} = {2}")
        @CsvSource(nullValues = "missing", value = {
            "TC-002-33, id,    99,          Customer not found",
            "TC-002-34, name,  missing,     Name must be between 3 and 50 characters",
            "TC-002-35, name,  60 letters,  Name must be between 3 and 50 characters",
            "TC-002-36, phone, 07912,       Phone must be 10 digits and start with 07",
            "TC-002-37, phone, 0771234567,  Updated",
            "TC-002-38, phone, 0780000000,  Phone number already exists",
            "TC-002-39, phone, 0791234567,  Updated"
        })
        void takesEveryDecisionOutcome(String id, String field, String value, String expected) {
            assertEquals(expected, updateWith(field, value));
        }
    }

    /**
     * Updates Sara with one changed field. Returns "Updated" or the error message, and checks what was saved:
     * the new values after an update, or her old data after an error.
     */
    private String updateWith(String field, String value) {
        String text = expand(value);
        long id = field.equals("id") ? Long.parseLong(text) : sara.id();
        String name = field.equals("name") ? text : NEW_NAME;
        String phone = field.equals("phone") ? text : SARA_PHONE;
        String address = field.equals("address") ? text : NEW_ADDRESS;
        try {
            customers.update(id, name, phone, address);
        } catch (ValidationException | NotFoundException | BusinessRuleException error) {
            assertEquals(sara, savedSara());
            return error.getMessage();
        }
        Customer expected = new Customer(sara.id(), name, phone, address, sara.status(), sara.createdAt());
        assertEquals(expected, savedSara());
        return "Updated";
    }

    private Customer savedSara() {
        return customerDao.findById(sara.id()).orElseThrow();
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
