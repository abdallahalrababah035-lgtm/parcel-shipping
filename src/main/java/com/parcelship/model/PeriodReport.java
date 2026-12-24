package com.parcelship.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Totals for a period, including both its first and last day. */
public record PeriodReport(
        LocalDate fromDate,
        LocalDate toDate,
        int createdShipments,
        int deliveredShipments,
        BigDecimal revenue) {
}
