package com.parcelship.service;

import com.parcelship.dao.sqlite.Database;
import com.parcelship.dao.sqlite.SqliteCustomerDao;
import com.parcelship.dao.sqlite.SqlitePaymentDao;
import com.parcelship.dao.sqlite.SqliteShipmentDao;
import com.parcelship.dao.sqlite.SqliteStatusHistoryDao;
import com.parcelship.model.Parcel;
import com.parcelship.model.Payment;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.model.StatusHistoryEntry;
import com.parcelship.validation.ContactValidator;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** Gives each test of requirements 16 to 22 a new temporary database with one customer, and a fixed clock. */
abstract class ShipmentTestBase {

    static final String TRACKING_NUMBER = "PS000001";
    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-31T10:00:00Z"), ZoneOffset.UTC);
    static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    @TempDir
    Path folder;

    final ContactValidator contactValidator = new ContactValidator();
    Database database;
    SqliteCustomerDao customerDao;
    SqliteShipmentDao shipmentDao;
    SqlitePaymentDao paymentDao;
    SqliteStatusHistoryDao historyDao;
    ShipmentLookup lookup;

    @BeforeEach
    void openDatabase() {
        database = new Database(folder.resolve("test.db"));
        customerDao = new SqliteCustomerDao(database);
        shipmentDao = new SqliteShipmentDao(database);
        paymentDao = new SqlitePaymentDao(database);
        historyDao = new SqliteStatusHistoryDao(database);
        lookup = new ShipmentLookup(shipmentDao, paymentDao);
        new CustomerService(customerDao, shipmentDao, contactValidator, CLOCK)
                .register("Sara Ali", "0791234567", "Amman, Jubaiha");
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    /** Saves an unpaid CREATED shipment with its first history entry. */
    Shipment insertShipment(String trackingNumber, String total, LocalDateTime createdAt) {
        Parcel parcel = new Parcel(new BigDecimal("1.1"), 20, 20, 20);
        ShipmentRequest details = new ShipmentRequest(1, "Lina Khaled", "0771234567", "Irbid center",
                parcel, 50, ServiceType.STANDARD, false, null);
        long id = shipmentDao.insert(trackingNumber, details, 0, new BigDecimal(total), createdAt);
        historyDao.insert(new StatusHistoryEntry(id, null, ShipmentStatus.CREATED, createdAt));
        return lookup.find(trackingNumber);
    }

    void insertPayment(Shipment shipment, LocalDateTime paidAt) {
        paymentDao.insert(shipment.id(), shipment.total(), shipment.total(), paidAt);
    }

    Shipment savedShipment() {
        return lookup.find(TRACKING_NUMBER);
    }

    Optional<Payment> savedPayment() {
        return paymentDao.findByShipmentId(savedShipment().id());
    }

    List<StatusHistoryEntry> savedHistory() {
        return historyDao.findByShipmentId(savedShipment().id());
    }

    /** Everything saved for the shipment. Tests compare it before and after an error. */
    List<Object> savedState() {
        return List.of(savedShipment(), savedPayment(), savedHistory());
    }
}
