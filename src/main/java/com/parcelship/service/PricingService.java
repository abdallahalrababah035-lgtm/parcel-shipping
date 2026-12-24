package com.parcelship.service;

import com.parcelship.config.BusinessRules;
import com.parcelship.exception.ValidationException;
import com.parcelship.model.Parcel;
import com.parcelship.model.PriceBreakdown;
import com.parcelship.model.ServiceType;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calculates shipment prices. It uses no screens and no database. */
public class PricingService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final ParcelValidator parcelValidator;

    public PricingService(ParcelValidator parcelValidator) {
        this.parcelValidator = parcelValidator;
    }

    /** REQ-010 */
    public BigDecimal basePrice(BigDecimal weightKg) {
        parcelValidator.validateWeight(weightKg);
        if (weightKg.compareTo(BusinessRules.WEIGHT_TIER_1_MAX_KG) <= 0) {
            return BusinessRules.WEIGHT_TIER_1_PRICE;
        }
        if (weightKg.compareTo(BusinessRules.WEIGHT_TIER_2_MAX_KG) <= 0) {
            return BusinessRules.WEIGHT_TIER_2_PRICE;
        }
        if (weightKg.compareTo(BusinessRules.WEIGHT_TIER_3_MAX_KG) <= 0) {
            return BusinessRules.WEIGHT_TIER_3_PRICE;
        }
        return BusinessRules.WEIGHT_TIER_4_PRICE;
    }

    /** REQ-011 */
    public BigDecimal distanceSurcharge(int distanceKm) {
        parcelValidator.validateDistance(distanceKm);
        if (distanceKm <= BusinessRules.DISTANCE_TIER_1_MAX_KM) {
            return BusinessRules.DISTANCE_TIER_1_FEE;
        }
        if (distanceKm <= BusinessRules.DISTANCE_TIER_2_MAX_KM) {
            return BusinessRules.DISTANCE_TIER_2_FEE;
        }
        return BusinessRules.DISTANCE_TIER_3_FEE;
    }

    /** REQ-012 */
    public BigDecimal oversizeSurcharge(Parcel parcel) {
        parcelValidator.validateDimensions(parcel);
        if (parcel.dimensionSumCm() > BusinessRules.OVERSIZE_LIMIT_CM) {
            return BusinessRules.OVERSIZE_FEE;
        }
        return money(BigDecimal.ZERO);
    }

    /** REQ-013 */
    public BigDecimal applyServiceType(ServiceType serviceType, BigDecimal weightKg, BigDecimal subtotal) {
        if (serviceType == null) {
            throw new ValidationException("Service type is required");
        }
        if (serviceType == ServiceType.STANDARD) {
            return money(subtotal.multiply(BusinessRules.STANDARD_MULTIPLIER));
        }
        if (weightKg.compareTo(BusinessRules.EXPRESS_MAX_WEIGHT_KG) > 0) {
            throw new ValidationException("Express service is limited to "
                    + BusinessRules.EXPRESS_MAX_WEIGHT_KG + " kg");
        }
        return money(subtotal.multiply(BusinessRules.EXPRESS_MULTIPLIER));
    }

    /** REQ-014 */
    public BigDecimal insuranceFee(boolean insured, BigDecimal declaredValue) {
        if (!insured) {
            return money(BigDecimal.ZERO);
        }
        parcelValidator.validateDeclaredValue(declaredValue);
        if (declaredValue.compareTo(BusinessRules.INSURANCE_FLAT_MAX_VALUE) <= 0) {
            return BusinessRules.INSURANCE_FLAT_FEE;
        }
        return money(declaredValue.multiply(BusinessRules.INSURANCE_RATE));
    }

    /** REQ-015 */
    public int discountPercent(int deliveredShipments) {
        if (deliveredShipments < 0) {
            throw new ValidationException("Delivered shipments cannot be negative");
        }
        if (deliveredShipments >= BusinessRules.LOYALTY_TIER_2_MIN_DELIVERED) {
            return BusinessRules.LOYALTY_TIER_2_PERCENT;
        }
        if (deliveredShipments >= BusinessRules.LOYALTY_TIER_1_MIN_DELIVERED) {
            return BusinessRules.LOYALTY_TIER_1_PERCENT;
        }
        return BusinessRules.LOYALTY_NO_DISCOUNT_PERCENT;
    }

    /** REQ-016: (base + distance + oversize) x service x (1 - discount) + insurance */
    public PriceBreakdown calculateTotal(ShipmentRequest request, int deliveredShipments) {
        Parcel parcel = request.parcel();
        BigDecimal base = basePrice(parcel.weightKg());
        BigDecimal distance = distanceSurcharge(request.distanceKm());
        BigDecimal oversize = oversizeSurcharge(parcel);
        BigDecimal subtotal = base.add(distance).add(oversize);
        BigDecimal afterService = applyServiceType(request.serviceType(), parcel.weightKg(), subtotal);
        int discount = discountPercent(deliveredShipments);
        BigDecimal insurance = insuranceFee(request.insured(), request.declaredValue());
        BigDecimal total = applyDiscount(afterService, discount).add(insurance);
        return new PriceBreakdown(base, distance, oversize, afterService, discount, insurance, total);
    }

    private BigDecimal applyDiscount(BigDecimal amount, int percent) {
        BigDecimal remaining = ONE_HUNDRED.subtract(BigDecimal.valueOf(percent));
        return money(amount.multiply(remaining).divide(ONE_HUNDRED));
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(BusinessRules.MONEY_DECIMALS, RoundingMode.HALF_UP);
    }
}
