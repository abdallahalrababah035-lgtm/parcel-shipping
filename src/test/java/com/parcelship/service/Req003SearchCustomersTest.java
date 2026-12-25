package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Customer;
import com.parcelship.validation.ContactValidator;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Requirement 3. Each group matches one table of the test document, and each row has the same test case ID. */
@DisplayName("REQ-003: Search Customers")
class Req003SearchCustomersTest {

    @TempDir
    Path folder;

    private Database database;
    private CustomerService customers;

    @BeforeEach
    void setUp() {
        database = new Database(folder.resolve("test.db"));
        customers = new CustomerService(new SqliteCustomerDao(database), new SqliteShipmentDao(database),
                new ContactValidator(), Clock.systemDefaultZone());
        customers.register("Omar Saleh", "0780000000", "Irbid center");
        customers.register("Sara Ali", "0791234567", "Amman, Jubaiha");
        customers.register("Sara Hasan", "0772222222", "Zarqa center");
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Nested
    @DisplayName("Table 3-1: Equivalence partitions")
    class EquivalencePartitions {

        @ParameterizedTest(name = "{0}: search for {1}")
        @CsvSource(nullValues = "missing", value = {
            "TC-003-01, Ali,        Sara Ali",
            "TC-003-02, omar,       Omar Saleh",
            "TC-003-03, 0791,       Sara Ali",
            "TC-003-04, Sara,       'Sara Ali, Sara Hasan'",
            "TC-003-05, Khaled,     No customers found",
            "TC-003-06, S,          Search text must be between 3 and 50 characters",
            "TC-003-07, 60 letters, Search text must be between 3 and 50 characters",
            "TC-003-08, missing,    Search text must be between 3 and 50 characters",
            "TC-003-09, 5 spaces,   Search text must be between 3 and 50 characters"
        })
        void checksOneValueFromEachPartition(String id, String text, String expected) {
            assertEquals(expected, resultFor(text));
        }
    }

    @Nested
    @DisplayName("Table 3-2: 2-value BVA")
    class BoundaryValues {

        @ParameterizedTest(name = "{0}: search for {1}")
        @CsvSource({
            "TC-003-10, Al,         Search text must be between 3 and 50 characters",
            "TC-003-11, Ali,        Sara Ali",
            "TC-003-12, 50 letters, No customers found",
            "TC-003-13, 51 letters, Search text must be between 3 and 50 characters"
        })
        void checksEachBoundaryAndItsOutsideNeighbour(String id, String text, String expected) {
            assertEquals(expected, resultFor(text));
        }
    }

    @Nested
    @DisplayName("Table 3-3: Statement coverage")
    class StatementCoverage {

        @ParameterizedTest(name = "{0}: search for {1}")
        @CsvSource({
            "TC-003-14, Ali, Sara Ali",
            "TC-003-15, S,   Search text must be between 3 and 50 characters"
        })
        void executesEveryStatement(String id, String text, String expected) {
            assertEquals(expected, resultFor(text));
        }
    }

    @Nested
    @DisplayName("Table 3-4: Branch coverage")
    class BranchCoverage {

        @ParameterizedTest(name = "{0}: search for {1}")
        @CsvSource(nullValues = "missing", value = {
            "TC-003-16, missing,    Search text must be between 3 and 50 characters",
            "TC-003-17, 60 letters, Search text must be between 3 and 50 characters",
            "TC-003-18, Ali,        Sara Ali"
        })
        void takesEveryDecisionOutcome(String id, String text, String expected) {
            assertEquals(expected, resultFor(text));
        }
    }

    /** Returns the names that were found, "No customers found", or the error message. */
    private String resultFor(String text) {
        try {
            List<Customer> found = customers.search(expand(text));
            if (found.isEmpty()) {
                return "No customers found";
            }
            return found.stream().map(Customer::name).collect(Collectors.joining(", "));
        } catch (ValidationException error) {
            return error.getMessage();
        }
    }

    /** Turns "50 letters" into 50 letters and "5 spaces" into 5 spaces. Other values stay the same. */
    private String expand(String value) {
        if (value == null || !value.matches("[0-9]+ (letters|spaces)")) {
            return value;
        }
        String[] parts = value.split(" ");
        String character = parts[1].equals("letters") ? "a" : " ";
        return character.repeat(Integer.parseInt(parts[0]));
    }
}
