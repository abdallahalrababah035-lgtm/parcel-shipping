package com.parcelship.validation;

import com.parcelship.config.BusinessRules;
import com.parcelship.exception.ValidationException;

/** Checks names, phones, addresses and other short texts. Each method returns the text without outer spaces. */
public class ContactValidator {

    public String validateName(String name) {
        return validateText(name, "Name", BusinessRules.NAME_MIN_LENGTH, BusinessRules.NAME_MAX_LENGTH);
    }

    public String validateAddress(String address) {
        return validateText(address, "Address",
                BusinessRules.ADDRESS_MIN_LENGTH, BusinessRules.ADDRESS_MAX_LENGTH);
    }

    public String validatePhone(String phone) {
        String cleaned = clean(phone);
        if (!cleaned.matches(BusinessRules.PHONE_PATTERN)) {
            throw new ValidationException("Phone must be 10 digits and start with 07");
        }
        return cleaned;
    }

    public String validateText(String text, String label, int minLength, int maxLength) {
        String cleaned = clean(text);
        if (cleaned.length() < minLength || cleaned.length() > maxLength) {
            throw new ValidationException(
                    label + " must be between " + minLength + " and " + maxLength + " characters");
        }
        return cleaned;
    }

    private String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
