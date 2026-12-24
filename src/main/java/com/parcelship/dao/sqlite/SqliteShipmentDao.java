package com.parcelship.dao.sqlite;

import com.parcelship.dao.ShipmentDao;
import com.parcelship.model.Parcel;
import com.parcelship.model.ServiceType;
import com.parcelship.model.Shipment;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.model.ShipmentStatus;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Shipment data in SQLite. */
public class SqliteShipmentDao implements ShipmentDao {

    private final Database database;

    public SqliteShipmentDao(Database database) {
        this.database = database;
    }

    @Override
    public long nextNumber() {
        return database.queryNumber("SELECT COALESCE(MAX(id), 0) + 1 FROM shipments");
    }

    @Override
    public long insert(String trackingNumber, ShipmentRequest details, int discountPercent,
            BigDecimal total, LocalDateTime createdAt) {
        Parcel parcel = details.parcel();
        return database.insert("""
                INSERT INTO shipments (tracking_number, customer_id, receiver_name, receiver_phone,
                    receiver_address, weight_grams, length_cm, width_cm, height_cm, distance_km,
                    service_type, declared_value_qirsh, discount_percent, total_qirsh, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                trackingNumber, details.customerId(), details.receiverName(), details.receiverPhone(),
                details.receiverAddress(), SqlValues.toGrams(parcel.weightKg()), parcel.lengthCm(),
                parcel.widthCm(), parcel.heightCm(), details.distanceKm(), details.serviceType().name(),
                insuredValue(details), discountPercent, SqlValues.toQirsh(total), SqlValues.toText(createdAt));
    }

    @Override
    public void updateDetails(long id, ShipmentRequest details, int discountPercent, BigDecimal total) {
        Parcel parcel = details.parcel();
        database.update("""
                UPDATE shipments SET customer_id = ?, receiver_name = ?, receiver_phone = ?,
                    receiver_address = ?, weight_grams = ?, length_cm = ?, width_cm = ?, height_cm = ?,
                    distance_km = ?, service_type = ?, declared_value_qirsh = ?, discount_percent = ?,
                    total_qirsh = ?
                WHERE id = ?
                """,
                details.customerId(), details.receiverName(), details.receiverPhone(),
                details.receiverAddress(), SqlValues.toGrams(parcel.weightKg()), parcel.lengthCm(),
                parcel.widthCm(), parcel.heightCm(), details.distanceKm(), details.serviceType().name(),
                insuredValue(details), discountPercent, SqlValues.toQirsh(total), id);
    }

    @Override
    public void updateStatus(long id, ShipmentStatus status) {
        database.update("UPDATE shipments SET status = ? WHERE id = ?", status.name(), id);
    }

    @Override
    public void cancel(long id, String reason) {
        database.update("UPDATE shipments SET status = ?, cancel_reason = ? WHERE id = ?",
                ShipmentStatus.CANCELLED.name(), reason, id);
    }

    @Override
    public void markDelivered(long id, String receivedBy, LocalDateTime deliveredAt) {
        database.update("UPDATE shipments SET status = ?, received_by = ?, delivered_at = ? WHERE id = ?",
                ShipmentStatus.DELIVERED.name(), receivedBy, SqlValues.toText(deliveredAt), id);
    }

    @Override
    public void recordFailedAttempt(long id, int failedAttempts, ShipmentStatus newStatus) {
        database.update("UPDATE shipments SET failed_attempts = ?, status = ? WHERE id = ?",
                failedAttempts, newStatus.name(), id);
    }

    @Override
    public Optional<Shipment> findByTrackingNumber(String trackingNumber) {
        return database.query("SELECT * FROM shipments WHERE tracking_number = ?",
                this::toShipment, trackingNumber).stream().findFirst();
    }

    @Override
    public List<Shipment> findAll() {
        return database.query("SELECT * FROM shipments ORDER BY id DESC", this::toShipment);
    }

    @Override
    public int countActiveByCustomer(long customerId) {
        return (int) database.queryNumber("""
                SELECT COUNT(*) FROM shipments
                WHERE customer_id = ? AND status IN ('CREATED', 'IN_TRANSIT', 'OUT_FOR_DELIVERY')
                """, customerId);
    }

    @Override
    public int countDeliveredByCustomer(long customerId) {
        return (int) database.queryNumber(
                "SELECT COUNT(*) FROM shipments WHERE customer_id = ? AND status = 'DELIVERED'", customerId);
    }

    private Long insuredValue(ShipmentRequest details) {
        return details.insured() ? SqlValues.toQirsh(details.declaredValue()) : null;
    }

    private Shipment toShipment(ResultSet row) throws SQLException {
        return new Shipment(
                row.getLong("id"),
                row.getString("tracking_number"),
                toDetails(row),
                row.getInt("discount_percent"),
                SqlValues.toMoney(row.getLong("total_qirsh")),
                ShipmentStatus.valueOf(row.getString("status")),
                row.getInt("failed_attempts"),
                row.getString("cancel_reason"),
                row.getString("received_by"),
                SqlValues.readDateTime(row, "created_at"),
                SqlValues.readDateTime(row, "delivered_at"));
    }

    private ShipmentRequest toDetails(ResultSet row) throws SQLException {
        Parcel parcel = new Parcel(
                SqlValues.toKg(row.getLong("weight_grams")),
                row.getInt("length_cm"),
                row.getInt("width_cm"),
                row.getInt("height_cm"));
        BigDecimal declaredValue = SqlValues.readOptionalMoney(row, "declared_value_qirsh");
        return new ShipmentRequest(
                row.getLong("customer_id"),
                row.getString("receiver_name"),
                row.getString("receiver_phone"),
                row.getString("receiver_address"),
                parcel,
                row.getInt("distance_km"),
                ServiceType.valueOf(row.getString("service_type")),
                declaredValue != null,
                declaredValue);
    }
}
