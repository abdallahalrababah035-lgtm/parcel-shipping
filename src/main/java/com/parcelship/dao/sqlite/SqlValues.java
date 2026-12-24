package com.parcelship.dao.sqlite;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Converts between Java values and the values stored in SQLite. */
final class SqlValues {

    private static final int QIRSH_DIGITS = 2;
    private static final int GRAM_DIGITS = 3;
    private static final int WEIGHT_DECIMALS = 1;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private SqlValues() {
        // Static methods only
    }

    /** 21.10 JOD becomes 2110 qirsh. */
    static Long toQirsh(BigDecimal money) {
        return money == null ? null : money.movePointRight(QIRSH_DIGITS).longValueExact();
    }

    static BigDecimal toMoney(long qirsh) {
        return BigDecimal.valueOf(qirsh, QIRSH_DIGITS);
    }

    static BigDecimal readOptionalMoney(ResultSet row, String column) throws SQLException {
        long qirsh = row.getLong(column);
        return row.wasNull() ? null : toMoney(qirsh);
    }

    /** 5.1 kg becomes 5100 grams. */
    static long toGrams(BigDecimal weightKg) {
        return weightKg.movePointRight(GRAM_DIGITS).longValueExact();
    }

    static BigDecimal toKg(long grams) {
        return BigDecimal.valueOf(grams, GRAM_DIGITS).setScale(WEIGHT_DECIMALS);
    }

    static String toText(LocalDateTime dateTime) {
        return dateTime.format(DATE_TIME);
    }

    static String startOf(LocalDate date) {
        return toText(date.atStartOfDay());
    }

    static LocalDateTime readDateTime(ResultSet row, String column) throws SQLException {
        String text = row.getString(column);
        return text == null ? null : LocalDateTime.parse(text, DATE_TIME);
    }
}
