package com.parcelship.dao.sqlite;

import com.parcelship.dao.StatusHistoryDao;
import com.parcelship.model.ShipmentStatus;
import com.parcelship.model.StatusHistoryEntry;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Status changes in SQLite. */
public class SqliteStatusHistoryDao implements StatusHistoryDao {

    private final Database database;

    public SqliteStatusHistoryDao(Database database) {
        this.database = database;
    }

    @Override
    public void insert(StatusHistoryEntry entry) {
        String fromStatus = entry.fromStatus() == null ? null : entry.fromStatus().name();
        database.update("""
                INSERT INTO status_history (shipment_id, from_status, to_status, changed_at)
                VALUES (?, ?, ?, ?)
                """,
                entry.shipmentId(), fromStatus, entry.toStatus().name(), SqlValues.toText(entry.changedAt()));
    }

    @Override
    public List<StatusHistoryEntry> findByShipmentId(long shipmentId) {
        return database.query("SELECT * FROM status_history WHERE shipment_id = ? ORDER BY id",
                this::toEntry, shipmentId);
    }

    private StatusHistoryEntry toEntry(ResultSet row) throws SQLException {
        String fromStatus = row.getString("from_status");
        return new StatusHistoryEntry(
                row.getLong("shipment_id"),
                fromStatus == null ? null : ShipmentStatus.valueOf(fromStatus),
                ShipmentStatus.valueOf(row.getString("to_status")),
                SqlValues.readDateTime(row, "changed_at"));
    }
}
