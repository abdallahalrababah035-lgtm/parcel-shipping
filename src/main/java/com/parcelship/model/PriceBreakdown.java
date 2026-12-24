package com.parcelship.model;

import java.math.BigDecimal;

/** Each part of a shipment price, shown to the clerk before saving. */
public record PriceBreakdown(
        BigDecimal basePrice,
        BigDecimal distanceSurcharge,
        BigDecimal oversizeSurcharge,
        BigDecimal priceAfterService,
        int discountPercent,
        BigDecimal insuranceFee,
        BigDecimal total) {
}
