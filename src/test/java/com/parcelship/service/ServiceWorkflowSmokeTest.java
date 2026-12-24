package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqlitePaymentDao;
import com.parcelship.dao.sqlite.SqliteReportDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.dao.sqlite.SqliteStatusHistoryDao;
import com.parcelship.exception.BusinessRuleException;
import com.parcelship.exception.NotFoundException;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Customer;
import com.parcelship.model.CustomerStatus;
import com.parcelship.model.Parcel;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.PeriodReport;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.validation.ContactValidator;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

/** Quick check of the main workflows with a real temporary database. */
class ServiceWorkflowSmokeTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 31);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-31T10:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path folder;

    private Database database;
    private CustomerService customers;
    private ShipmentService shipments;
    private PaymentService payments;
    private TrackingService tracking;
    private ReportService reports;

    @BeforeEach
    void setUp() {
        database = new Database(folder.resolve("test.db"));
        SqliteCustomerDao customerDao = new SqliteCustomerDao(database);
        SqliteShipmentDao shipmentDao = new SqliteShipmentDao(database);
        SqlitePaymentDao paymentDao = new SqlitePaymentDao(database);
        SqliteStatusHistoryDao historyDao = new SqliteStatusHistoryDao(database);
        ContactValidator contactValidator = new ContactValidator();
        PricingService pricing = new PricingService(new ParcelValidator());
        ShipmentLookup lookup = new ShipmentLookup(shipmentDao, paymentDao);
        customers = new CustomerService(customerDao, shipmentDao, contactValidator, CLOCK);
        shipments = new ShipmentService(shipmentDao, customerDao, paymentDao, historyDao, lookup,
                pricing, contactValidator, database, CLOCK);
        payments = new PaymentService(paymentDao, lookup, CLOCK);
        tracking = new TrackingService(shipmentDao, historyDao, lookup, contactValidator, database, CLOCK);
        reports = new ReportService(new SqliteReportDao(database), CLOCK);
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void shipmentIsPaidAndDelivered() {
        String number = createShipment("1.0").trackingNumber();
        assertEquals("PS000001", number);
        assertRejected("Shipment must be paid before dispatch", () -> tracking.advance(number));

        assertEquals(new BigDecimal("3.00"), payments.pay(number, new BigDecimal("5.00")).change());
        assertRejected("Shipment is already paid", () -> payments.pay(number, new BigDecimal("5.00")));
        assertRejected("A paid shipment cannot be edited",
                () -> shipments.editUnpaid(number, request(1, "2.0")));

        assertEquals(ShipmentStatus.IN_TRANSIT, tracking.advance(number).status());
        assertRejected("Only a CREATED shipment can be cancelled",
                () -> shipments.cancel(number, "Customer request"));
        assertEquals(ShipmentStatus.OUT_FOR_DELIVERY, tracking.advance(number).status());
        assertEquals(ShipmentStatus.DELIVERED, tracking.confirmDelivery(number, "Omar Saleh").status());
        assertEquals(4, tracking.track(number).history().size());
        assertEquals(PaymentStatus.PAID, tracking.track(number).paymentStatus());

        PeriodReport report = reports.generate(LocalDate.of(2026, 12, 1), TODAY);
        assertEquals(1, report.createdShipments());
        assertEquals(1, report.deliveredShipments());
        assertEquals(new BigDecimal("2.00"), report.revenue());
    }

    @Test
    void cancellingAPaidShipmentRefundsIt() {
        String number = createShipment("1.1").trackingNumber();
        payments.pay(number, new BigDecimal("3.50"));

        assertEquals(new BigDecimal("3.50"), shipments.cancel(number, "Customer request"));
        assertEquals(ShipmentStatus.CANCELLED, tracking.track(number).shipment().status());
        assertEquals(PaymentStatus.REFUNDED, tracking.track(number).paymentStatus());
        assertEquals(new BigDecimal("0.00"), reports.generate(TODAY, TODAY).revenue());
    }

    @Test
    void thirdFailedAttemptReturnsTheShipment() {
        String number = createShipment("1.0").trackingNumber();
        payments.pay(number, new BigDecimal("2.00"));
        tracking.advance(number);
        for (int attempt = 1; attempt <= 2; attempt++) {
            tracking.advance(number);
            assertEquals(ShipmentStatus.IN_TRANSIT, tracking.recordFailedAttempt(number).status());
        }
        tracking.advance(number);
        Shipment returned = tracking.recordFailedAttempt(number);
        assertEquals(ShipmentStatus.RETURNED, returned.status());
        assertEquals(3, returned.failedAttempts());
    }

    @Test
    void editingAnUnpaidShipmentRecalculatesItsTotal() {
        Shipment shipment = createShipment("1.0");
        assertEquals(new BigDecimal("2.00"), shipment.total());

        Shipment edited = shipments.editUnpaid(shipment.trackingNumber(),
                request(shipment.details().customerId(), "1.1"));
        assertEquals(new BigDecimal("3.50"), edited.total());
    }

    @Test
    void customerRulesAreApplied() {
        Customer sara = customers.register(" Sara Ali ", "0791234567", "Amman, Jubaiha");
        Customer omar = customers.register("Omar Saleh", "0781234567", "Irbid center");
        assertEquals("Sara Ali", sara.name());
        assertEquals(1, customers.search("sar").size());
        assertThrows(ValidationException.class, () -> customers.search("sa"));
        assertRejected("Phone number already exists",
                () -> customers.update(omar.id(), "Omar Saleh", "0791234567", "Irbid center"));
        assertEquals("Sara Ahmad",
                customers.update(sara.id(), "Sara Ahmad", "0791234567", "Amman, Jubaiha").name());

        String number = shipments.create(request(sara.id(), "1.0")).trackingNumber();
        assertRejected("Customer has active shipments", () -> customers.deactivate(sara.id()));
        assertEquals(new BigDecimal("0.00"), shipments.cancel(number, "Wrong address"));
        assertEquals(CustomerStatus.INACTIVE, customers.deactivate(sara.id()).status());
        assertRejected("Customer is inactive", () -> shipments.create(request(sara.id(), "1.0")));
    }

    @Test
    void wrongInputIsRejected() {
        String number = createShipment("1.0").trackingNumber();
        assertThrows(ValidationException.class, () -> tracking.track("PS00001"));
        assertThrows(NotFoundException.class, () -> tracking.track("PS999999"));
        assertThrows(ValidationException.class, () -> payments.pay(number, new BigDecimal("1.99")));
        assertThrows(ValidationException.class, () -> payments.pay(number, new BigDecimal("100.01")));
        assertThrows(ValidationException.class, () -> shipments.cancel(number, "Oops"));
        assertThrows(ValidationException.class, () -> reports.generate(TODAY, TODAY.plusDays(1)));
        assertThrows(ValidationException.class, () -> reports.generate(TODAY.minusDays(31), TODAY));
        assertEquals(1, reports.generate(TODAY.minusDays(30), TODAY).createdShipments());
    }

    private void assertRejected(String message, Executable action) {
        assertEquals(message, assertThrows(BusinessRuleException.class, action).getMessage());
    }

    private Shipment createShipment(String weight) {
        Customer customer = customers.register("Sara Ali", "0791234567", "Amman, Jubaiha");
        return shipments.create(request(customer.id(), weight));
    }

    private ShipmentRequest request(long customerId, String weight) {
        Parcel parcel = new Parcel(new BigDecimal(weight), 50, 50, 50);
        return new ShipmentRequest(customerId, "Omar Saleh", "0781234567", "Irbid center",
                parcel, 50, ServiceType.STANDARD, false, null);
    }
}
