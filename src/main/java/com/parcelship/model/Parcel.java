package com.parcelship.model;

import java.math.BigDecimal;

/** Physical details of the parcel. */
public record Parcel(BigDecimal weightKg, int lengthCm, int widthCm, int heightCm) {

    public int dimensionSumCm() {
        return lengthCm + widthCm + heightCm;
    }
}
