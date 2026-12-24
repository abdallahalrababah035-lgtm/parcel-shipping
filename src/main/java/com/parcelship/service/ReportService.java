package com.parcelship.service;

import com.parcelship.config.BusinessRules;
import com.parcelship.dao.ReportDao;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.PeriodReport;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Creates the period report. */
public class ReportService {

    private final ReportDao reportDao;
    private final Clock clock;

    public ReportService(ReportDao reportDao, Clock clock) {
        this.reportDao = reportDao;
        this.clock = clock;
    }

    /** REQ-022: both dates are included. */
    public PeriodReport generate(LocalDate fromDate, LocalDate toDate) {
        validatePeriod(fromDate, toDate);
        return new PeriodReport(fromDate, toDate,
                reportDao.countCreated(fromDate, toDate),
                reportDao.countDelivered(fromDate, toDate),
                reportDao.sumPaid(fromDate, toDate));
    }

    private void validatePeriod(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null) {
            throw new ValidationException("Both dates are required");
        }
        if (fromDate.isAfter(toDate)) {
            throw new ValidationException("Start date must not be after end date");
        }
        if (toDate.isAfter(LocalDate.now(clock))) {
            throw new ValidationException("End date must not be in the future");
        }
        long days = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
        if (days > BusinessRules.REPORT_MAX_DAYS) {
            throw new ValidationException("Period must not exceed " + BusinessRules.REPORT_MAX_DAYS + " days");
        }
    }
}
