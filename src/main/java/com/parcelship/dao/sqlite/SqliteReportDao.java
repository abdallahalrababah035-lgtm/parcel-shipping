package com.parcelship.dao.sqlite;

import com.parcelship.dao.ReportDao;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Report totals from SQLite. */
public class SqliteReportDao implements ReportDao {

    private final Database database;

    public SqliteReportDao(Database database) {
        this.database = database;
    }

    @Override
    public int countCreated(LocalDate fromDate, LocalDate toDate) {
        return (int) total("SELECT COUNT(*) FROM shipments WHERE created_at >= ? AND created_at < ?",
                fromDate, toDate);
    }

    @Override
    public int countDelivered(LocalDate fromDate, LocalDate toDate) {
        return (int) total("SELECT COUNT(*) FROM shipments WHERE delivered_at >= ? AND delivered_at < ?",
                fromDate, toDate);
    }

    @Override
    public BigDecimal sumPaid(LocalDate fromDate, LocalDate toDate) {
        return SqlValues.toMoney(total("""
                SELECT COALESCE(SUM(amount_due_qirsh), 0) FROM payments
                WHERE status = 'PAID' AND paid_at >= ? AND paid_at < ?
                """, fromDate, toDate));
    }

    /** Uses the start of the day after toDate as the end, so that all of toDate is included. */
    private long total(String sql, LocalDate fromDate, LocalDate toDate) {
        return database.queryNumber(sql, SqlValues.startOf(fromDate), SqlValues.startOf(toDate.plusDays(1)));
    }
}
