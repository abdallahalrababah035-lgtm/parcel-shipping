package com.parcelship.dao.sqlite;

import com.parcelship.dao.PaymentDao;
import com.parcelship.model.Payment;
import com.parcelship.model.PaymentStatus;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

/** Payment data in SQLite. */
public class SqlitePaymentDao implements PaymentDao {

    private final Database database;

    public SqlitePaymentDao(Database database) {
        this.database = database;
    }

    @Override
    public long insert(long shipmentId, BigDecimal amountDue, BigDecimal amountReceived, LocalDateTime paidAt) {
        return database.insert("""
                INSERT INTO payments (shipment_id, amount_due_qirsh, amount_received_qirsh, status, paid_at)
                VALUES (?, ?, ?, ?, ?)
                """,
                shipmentId, SqlValues.toQirsh(amountDue), SqlValues.toQirsh(amountReceived),
                PaymentStatus.PAID.name(), SqlValues.toText(paidAt));
    }

    @Override
    public void markRefunded(long shipmentId, LocalDateTime refundedAt) {
        database.update("UPDATE payments SET status = ?, refunded_at = ? WHERE shipment_id = ?",
                PaymentStatus.REFUNDED.name(), SqlValues.toText(refundedAt), shipmentId);
    }

    @Override
    public Optional<Payment> findByShipmentId(long shipmentId) {
        return database.query("SELECT * FROM payments WHERE shipment_id = ?",
                this::toPayment, shipmentId).stream().findFirst();
    }

    private Payment toPayment(ResultSet row) throws SQLException {
        return new Payment(
                row.getLong("id"),
                row.getLong("shipment_id"),
                SqlValues.toMoney(row.getLong("amount_due_qirsh")),
                SqlValues.toMoney(row.getLong("amount_received_qirsh")),
                PaymentStatus.valueOf(row.getString("status")),
                SqlValues.readDateTime(row, "paid_at"),
                SqlValues.readDateTime(row, "refunded_at"));
    }
}
