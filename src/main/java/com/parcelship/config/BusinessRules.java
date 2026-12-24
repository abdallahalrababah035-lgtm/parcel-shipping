package com.parcelship.config;

import java.math.BigDecimal;

/** All limits and prices of the application, kept in one place. */
public final class BusinessRules {

    // Contact details
    public static final int NAME_MIN_LENGTH = 3;
    public static final int NAME_MAX_LENGTH = 50;
    public static final int ADDRESS_MIN_LENGTH = 5;
    public static final int ADDRESS_MAX_LENGTH = 100;
    public static final String PHONE_PATTERN = "07[0-9]{8}";
    public static final int SEARCH_MIN_LENGTH = 3;
    public static final int SEARCH_MAX_LENGTH = 50;

    // Parcel limits
    public static final BigDecimal WEIGHT_MIN_KG = new BigDecimal("0.1");
    public static final BigDecimal WEIGHT_MAX_KG = new BigDecimal("30.0");
    public static final int WEIGHT_DECIMALS = 1;
    public static final int DIMENSION_MIN_CM = 1;
    public static final int DIMENSION_MAX_CM = 150;
    public static final int DIMENSION_SUM_MAX_CM = 300;
    public static final int DISTANCE_MIN_KM = 1;
    public static final int DISTANCE_MAX_KM = 500;

    // Base price by weight
    public static final BigDecimal WEIGHT_TIER_1_MAX_KG = new BigDecimal("1.0");
    public static final BigDecimal WEIGHT_TIER_2_MAX_KG = new BigDecimal("5.0");
    public static final BigDecimal WEIGHT_TIER_3_MAX_KG = new BigDecimal("15.0");
    public static final BigDecimal WEIGHT_TIER_1_PRICE = new BigDecimal("2.00");
    public static final BigDecimal WEIGHT_TIER_2_PRICE = new BigDecimal("3.50");
    public static final BigDecimal WEIGHT_TIER_3_PRICE = new BigDecimal("6.00");
    public static final BigDecimal WEIGHT_TIER_4_PRICE = new BigDecimal("10.00");

    // Distance surcharge
    public static final int DISTANCE_TIER_1_MAX_KM = 50;
    public static final int DISTANCE_TIER_2_MAX_KM = 200;
    public static final BigDecimal DISTANCE_TIER_1_FEE = new BigDecimal("0.00");
    public static final BigDecimal DISTANCE_TIER_2_FEE = new BigDecimal("2.00");
    public static final BigDecimal DISTANCE_TIER_3_FEE = new BigDecimal("4.00");

    // Oversize surcharge
    public static final int OVERSIZE_LIMIT_CM = 150;
    public static final BigDecimal OVERSIZE_FEE = new BigDecimal("2.00");

    // Service type
    public static final BigDecimal STANDARD_MULTIPLIER = new BigDecimal("1.0");
    public static final BigDecimal EXPRESS_MULTIPLIER = new BigDecimal("1.5");
    public static final BigDecimal EXPRESS_MAX_WEIGHT_KG = new BigDecimal("20.0");

    // Insurance
    public static final BigDecimal DECLARED_VALUE_MIN = new BigDecimal("10.00");
    public static final BigDecimal DECLARED_VALUE_MAX = new BigDecimal("1000.00");
    public static final BigDecimal INSURANCE_FLAT_MAX_VALUE = new BigDecimal("100.00");
    public static final BigDecimal INSURANCE_FLAT_FEE = new BigDecimal("1.00");
    public static final BigDecimal INSURANCE_RATE = new BigDecimal("0.02");

    // Loyalty discount, by number of delivered shipments
    public static final int LOYALTY_TIER_1_MIN_DELIVERED = 5;
    public static final int LOYALTY_TIER_2_MIN_DELIVERED = 10;
    public static final int LOYALTY_NO_DISCOUNT_PERCENT = 0;
    public static final int LOYALTY_TIER_1_PERCENT = 5;
    public static final int LOYALTY_TIER_2_PERCENT = 10;

    // Money and payment
    public static final int MONEY_DECIMALS = 2;
    public static final BigDecimal PAYMENT_MAX = new BigDecimal("100.00");

    // Shipments and delivery
    public static final String TRACKING_PREFIX = "PS";
    public static final String TRACKING_PATTERN = "PS[0-9]{6}";
    public static final int CANCEL_REASON_MIN_LENGTH = 5;
    public static final int CANCEL_REASON_MAX_LENGTH = 100;
    public static final int MAX_FAILED_ATTEMPTS = 3;

    // Reports
    public static final int REPORT_MAX_DAYS = 31;

    private BusinessRules() {
        // Constants only
    }
}
