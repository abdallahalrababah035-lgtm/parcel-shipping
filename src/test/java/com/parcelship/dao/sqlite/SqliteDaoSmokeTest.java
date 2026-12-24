package com.parcelship.dao.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.parcelship.exception.DataAccessException;
import com.parcelship.model.Customer;
import com.parcelship.model.Parcel;
import com.parcelship.model.PaymentStatus;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.model.StatusHistoryEntry;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Quick check that data is really saved and read back. It uses a temporary database file. */
class SqliteDaoSmokeTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 24, 23, 59, 59);
    private static final LocalDate TODAY = NOW.toLocalDate();

    @TempDir
    Path folder;

    private Database database;

    @BeforeEach
    void openDatabase() {
        database = new Database(folder.resolve("test.db"));
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void customerIsStillThereAfterReopening() {
        long id = new SqliteCustomerDao(database).insert("سارة علي", "0791234567", "عمان، الجبيهة", NOW);
        database.close();
        openDatabase();

        SqliteCustomerDao customers = new SqliteCustomerDao(database);
        Customer saved = customers.findById(id).orElseThrow();
        assertEquals("سارة علي", saved.name());
        assertEquals(NOW, saved.createdAt());
        assertEquals(1, customers.search("سارة").size());
        assertEquals(1, customers.search("12345").size());
        assertEquals(0, customers.search("%%%").size());
    }

    @Test
    void duplicatePhoneIsRejected() {
        SqliteCustomerDao customers = new SqliteCustomerDao(database);
        customers.insert("Sara Ali", "0791234567", "Amman", NOW);
        assertThrows(DataAccessException.class, () -> customers.insert("Omar Saleh", "0791234567", "Irbid", NOW));
    }

    @Test
    void shipmentIsReadBackExactly() {
        SqliteShipmentDao shipments = new SqliteShipmentDao(database);
        ShipmentRequest insured = request(saveCustomer(), true);
        shipments.insert("PS000001", insured, 5, new BigDecimal("21.10"), NOW);

        Shipment saved = shipments.findByTrackingNumber("PS000001").orElseThrow();
        assertEquals(insured, saved.details());
        assertEquals(new BigDecimal("21.10"), saved.total());
        assertEquals(ShipmentStatus.CREATED, saved.status());
        assertEquals(2, shipments.nextNumber());

        ShipmentRequest uninsured = request(saved.details().customerId(), false);
        shipments.updateDetails(saved.id(), uninsured, 0, new BigDecimal("18.00"));
        assertEquals(uninsured, shipments.findByTrackingNumber("PS000001").orElseThrow().details());
    }

    @Test
    void reportCountsTheWholeLastDayAndSkipsRefunds() {
        SqliteShipmentDao shipments = new SqliteShipmentDao(database);
        SqlitePaymentDao payments = new SqlitePaymentDao(database);
        SqliteReportDao reports = new SqliteReportDao(database);
        long customer = saveCustomer();
        long first = shipments.insert("PS000001", request(customer, false), 0, new BigDecimal("10.00"), NOW);
        long second = shipments.insert("PS000002", request(customer, false), 0, new BigDecimal("5.00"), NOW);
        payments.insert(first, new BigDecimal("10.00"), new BigDecimal("20.00"), NOW);
        payments.insert(second, new BigDecimal("5.00"), new BigDecimal("5.00"), NOW);
        payments.markRefunded(second, NOW);
        shipments.markDelivered(first, "Omar Saleh", NOW);

        assertEquals(PaymentStatus.REFUNDED, payments.findByShipmentId(second).orElseThrow().status());
        assertEquals(2, reports.countCreated(TODAY, TODAY));
        assertEquals(1, reports.countDelivered(TODAY, TODAY));
        assertEquals(new BigDecimal("10.00"), reports.sumPaid(TODAY, TODAY));
        assertEquals(new BigDecimal("0.00"), reports.sumPaid(TODAY.minusDays(1), TODAY.minusDays(1)));
        assertEquals(1, shipments.countDeliveredByCustomer(customer));
        assertEquals(1, shipments.countActiveByCustomer(customer));
    }

    @Test
    void failedTransactionChangesNothing() {
        SqliteShipmentDao shipments = new SqliteShipmentDao(database);
        SqliteStatusHistoryDao history = new SqliteStatusHistoryDao(database);
        long id = shipments.insert("PS000001", request(saveCustomer(), false), 0, new BigDecimal("2.00"), NOW);
        long unknownShipment = 99;

        assertThrows(DataAccessException.class, () -> database.inTransaction(() -> {
            shipments.cancel(id, "Customer request");
            history.insert(new StatusHistoryEntry(unknownShipment, null, ShipmentStatus.CANCELLED, NOW));
            return null;
        }));
        assertEquals(ShipmentStatus.CREATED, shipments.findByTrackingNumber("PS000001").orElseThrow().status());
    }

    private long saveCustomer() {
        return new SqliteCustomerDao(database).insert("Sara Ali", "0791234567", "Amman", NOW);
    }

    private ShipmentRequest request(long customerId, boolean insured) {
        Parcel parcel = new Parcel(new BigDecimal("5.1"), 60, 50, 41);
        BigDecimal declaredValue = insured ? new BigDecimal("200.00") : null;
        return new ShipmentRequest(customerId, "Omar Saleh", "0781234567", "Irbid center",
                parcel, 201, ServiceType.EXPRESS, insured, declaredValue);
    }
}
