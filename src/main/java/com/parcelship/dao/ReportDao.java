package com.parcelship.dao;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Totals for a period. Both dates are included. */
public interface ReportDao {

    int countCreated(LocalDate fromDate, LocalDate toDate);

    int countDelivered(LocalDate fromDate, LocalDate toDate);

    /** Sum of PAID payments. Refunded payments are not counted. */
    BigDecimal sumPaid(LocalDate fromDate, LocalDate toDate);
}
