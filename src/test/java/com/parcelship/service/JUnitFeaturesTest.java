package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Customer;
import com.parcelship.model.CustomerStatus;
import com.parcelship.model.ServiceType;
import com.parcelship.validation.ContactValidator;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Shows the JUnit 5 features that the requirement tests do not need. The rules are the rules of the system. */
@DisplayName("JUnit 5 features")
class JUnitFeaturesTest {

    @Nested
    @Tag("pricing")
    @DisplayName("Features for the price rules")
    class PriceRules {

        private static PricingService pricing;

        /** Runs once before all tests of this group. The service has no state, so the tests can share it. */
        @BeforeAll
        static void createPricingService() {
            pricing = new PricingService(new ParcelValidator());
        }

        @RepeatedTest(5)
        @DisplayName("@RepeatedTest: the same weight always has the same price")
        void samePriceEveryTime() {
            assertEquals(new BigDecimal("2.00"), pricing.basePrice(new BigDecimal("1.0")));
        }

        @Test
        @Timeout(1)
        @DisplayName("@Timeout: a price is calculated in less than one second")
        void calculatesPriceQuickly() {
            assertEquals(new BigDecimal("10.00"), pricing.basePrice(new BigDecimal("30.0")));
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 50, 200, 500})
        @DisplayName("@ValueSource: valid distances are accepted")
        void acceptsValidDistances(int distanceKm) {
            assertDoesNotThrow(() -> pricing.distanceSurcharge(distanceKm));
        }

        @ParameterizedTest
        @NullSource
        @DisplayName("@NullSource: a missing weight is rejected")
        void rejectsMissingWeight(BigDecimal weight) {
            assertThrows(ValidationException.class, () -> pricing.basePrice(weight));
        }

        @ParameterizedTest
        @EnumSource(ServiceType.class)
        @DisplayName("@EnumSource: no service type makes the price lower")
        void serviceTypeNeverLowersPrice(ServiceType serviceType) {
            BigDecimal price = new BigDecimal("10.00");
            BigDecimal result = pricing.applyServiceType(serviceType, new BigDecimal("5.0"), price);
            assertTrue(result.compareTo(price) >= 0);
        }

        @ParameterizedTest
        @MethodSource("discounts")
        @DisplayName("@MethodSource: the discount depends on the delivered shipments")
        void givesLoyaltyDiscount(int deliveredShipments, int percent) {
            assertEquals(percent, pricing.discountPercent(deliveredShipments));
        }

        static Stream<Arguments> discounts() {
            return Stream.of(Arguments.of(4, 0), Arguments.of(5, 5), Arguments.of(10, 10));
        }

        @TestFactory
        @DisplayName("@TestFactory: one test is created for each weight tier")
        Stream<DynamicTest> createsOneTestForEachTier() {
            return Stream.of("1.0=2.00", "5.0=3.50", "15.0=6.00", "30.0=10.00")
                    .map(tier -> tier.split("="))
                    .map(tier -> DynamicTest.dynamicTest("up to " + tier[0] + " kg costs " + tier[1] + " JOD",
                            () -> assertEquals(tier[1], pricing.basePrice(new BigDecimal(tier[0])).toString())));
        }

        @Test
        @Disabled("TC-006-06 is a manual test: the text is rejected by the Shipments screen")
        @DisplayName("@Disabled: the weight abc is tested by hand")
        void rejectsTextAsWeight() {
        }
    }

    /** One customer is registered, updated and deactivated. The tests share one database and run in order. */
    @Nested
    @Tag("database")
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    @DisplayName("Features for the life of one customer")
    class CustomerLife {

        private Database database;
        private CustomerService customers;
        private Customer customer;

        @BeforeAll
        void openDatabase(@TempDir Path folder) {
            assumeTrue(Files.isWritable(folder), "The tests need a folder for the database");
            database = new Database(folder.resolve("features.db"));
            customers = new CustomerService(new SqliteCustomerDao(database), new SqliteShipmentDao(database),
                    new ContactValidator(), Clock.systemDefaultZone());
        }

        /** Runs once after all tests of this group. */
        @AfterAll
        void closeDatabase() {
            if (database != null) {
                database.close();
            }
        }

        @Test
        @Order(1)
        @DisplayName("@Order(1): register")
        void registersCustomer() {
            customer = customers.register("Sara Ali", "0791234567", "Amman, Jubaiha");
            assertAll(
                    () -> assertEquals("Sara Ali", customer.name()),
                    () -> assertEquals(CustomerStatus.ACTIVE, customer.status()));
        }

        @Test
        @Order(2)
        @DisplayName("@Order(2): update")
        void updatesCustomer() {
            customer = customers.update(customer.id(), "Sara Ahmad", "0791234567", "Irbid center");
            assertEquals("Sara Ahmad", customer.name());
        }

        @Test
        @Order(3)
        @DisplayName("@Order(3): deactivate")
        void deactivatesCustomer() {
            customer = customers.deactivate(customer.id());
            assertEquals(CustomerStatus.INACTIVE, customer.status());
        }
    }
}
