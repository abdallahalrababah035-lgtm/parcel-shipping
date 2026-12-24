package com.parcelship.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.parcelship.exception.ValidationException;
import com.parcelship.model.Parcel;
import com.parcelship.model.ServiceType;
import com.parcelship.model.ShipmentRequest;
import com.parcelship.validation.ParcelValidator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Quick check of the approved examples. The full EP, BVA and coverage tests come later. */
class PricingSmokeTest {

    private final PricingService pricing = new PricingService(new ParcelValidator());

    @Test
    void approvedExampleCosts21Point10() {
        ShipmentRequest request = request("5.1", ServiceType.EXPRESS, 201, 41, "200.00");
        assertEquals(new BigDecimal("21.10"), pricing.calculateTotal(request, 5).total());
    }

    @Test
    void smallStandardParcelCosts2() {
        ShipmentRequest request = request("1.0", ServiceType.STANDARD, 50, 40, null);
        assertEquals(new BigDecimal("2.00"), pricing.calculateTotal(request, 0).total());
    }

    @Test
    void expressAbove20KgIsRejected() {
        ShipmentRequest request = request("20.1", ServiceType.EXPRESS, 50, 40, null);
        ValidationException error =
                assertThrows(ValidationException.class, () -> pricing.calculateTotal(request, 0));
        assertEquals("Express service is limited to 20.0 kg", error.getMessage());
    }

    private ShipmentRequest request(String weight, ServiceType service, int distance, int height, String value) {
        Parcel parcel = new Parcel(new BigDecimal(weight), 60, 50, height);
        BigDecimal declaredValue = value == null ? null : new BigDecimal(value);
        return new ShipmentRequest(1, "Omar Saleh", "0781234567", "Irbid center",
                parcel, distance, service, value != null, declaredValue);
    }
}
