package com.parcelship.validation;

import com.parcelship.config.BusinessRules;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Parcel;
import java.math.BigDecimal;

/** Checks the measurements and declared value of a parcel. */
public class ParcelValidator {

    /** REQ-006 */
    public void validateWeight(BigDecimal weightKg) {
        if (isOutside(weightKg, BusinessRules.WEIGHT_MIN_KG, BusinessRules.WEIGHT_MAX_KG)) {
            throw new ValidationException("Weight must be between " + BusinessRules.WEIGHT_MIN_KG
                    + " and " + BusinessRules.WEIGHT_MAX_KG + " kg");
        }
        if (hasMoreDecimalsThan(weightKg, BusinessRules.WEIGHT_DECIMALS)) {
            throw new ValidationException("Weight must have at most one decimal place");
        }
    }

    /** REQ-007 */
    public void validateDimensions(Parcel parcel) {
        validateDimension("Length", parcel.lengthCm());
        validateDimension("Width", parcel.widthCm());
        validateDimension("Height", parcel.heightCm());
        if (parcel.dimensionSumCm() > BusinessRules.DIMENSION_SUM_MAX_CM) {
            throw new ValidationException("Sum of dimensions must not exceed "
                    + BusinessRules.DIMENSION_SUM_MAX_CM + " cm");
        }
    }

    public void validateDistance(int distanceKm) {
        if (distanceKm < BusinessRules.DISTANCE_MIN_KM || distanceKm > BusinessRules.DISTANCE_MAX_KM) {
            throw new ValidationException("Distance must be between " + BusinessRules.DISTANCE_MIN_KM
                    + " and " + BusinessRules.DISTANCE_MAX_KM + " km");
        }
    }

    public void validateDeclaredValue(BigDecimal declaredValue) {
        if (isOutside(declaredValue, BusinessRules.DECLARED_VALUE_MIN, BusinessRules.DECLARED_VALUE_MAX)) {
            throw new ValidationException("Declared value must be between " + BusinessRules.DECLARED_VALUE_MIN
                    + " and " + BusinessRules.DECLARED_VALUE_MAX + " JOD");
        }
        if (hasMoreDecimalsThan(declaredValue, BusinessRules.MONEY_DECIMALS)) {
            throw new ValidationException("Declared value must have at most two decimal places");
        }
    }

    private void validateDimension(String label, int valueCm) {
        if (valueCm < BusinessRules.DIMENSION_MIN_CM || valueCm > BusinessRules.DIMENSION_MAX_CM) {
            throw new ValidationException(label + " must be between " + BusinessRules.DIMENSION_MIN_CM
                    + " and " + BusinessRules.DIMENSION_MAX_CM + " cm");
        }
    }

    private boolean isOutside(BigDecimal value, BigDecimal min, BigDecimal max) {
        return value == null || value.compareTo(min) < 0 || value.compareTo(max) > 0;
    }

    private boolean hasMoreDecimalsThan(BigDecimal value, int decimals) {
        return value.stripTrailingZeros().scale() > decimals;
    }
}
