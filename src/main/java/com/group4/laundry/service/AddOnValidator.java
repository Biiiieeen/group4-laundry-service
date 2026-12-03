package com.group4.laundry.service;

import com.group4.laundry.model.AddOn;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class AddOnValidator {
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_UNIT_LENGTH = 20;
    public static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");

    private AddOnValidator() {
    }

    public static String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }

    public static BigDecimal parsePrice(String rawPrice) throws NumberFormatException {
        if (rawPrice == null || rawPrice.trim().isEmpty()) {
            throw new NumberFormatException("Price per unit is required.");
        }
        String cleaned = rawPrice.trim().replace(",", "");
        return new BigDecimal(cleaned);
    }

    public static List<String> validate(AddOn addOn) {
        List<String> errors = new ArrayList<>();
        if (addOn == null) {
            errors.add("Add-on details are missing.");
            return errors;
        }

        String name = normalizeText(addOn.getAddOnName());
        if (name.isEmpty()) {
            errors.add("Add-on name is required.");
        } else if (name.length() > MAX_NAME_LENGTH) {
            errors.add("Add-on name must not exceed " + MAX_NAME_LENGTH + " characters.");
        }

        String unit = normalizeText(addOn.getUnitLabel());
        if (unit.isEmpty()) {
            errors.add("Unit label is required.");
        } else if (unit.length() > MAX_UNIT_LENGTH) {
            errors.add("Unit label must not exceed " + MAX_UNIT_LENGTH + " characters.");
        }

        BigDecimal price = addOn.getPricePerUnit();
        if (price == null) {
            errors.add("Price per unit is required.");
        } else {
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                errors.add("Price per unit cannot be negative.");
            }
            if (price.scale() > 2) {
                errors.add("Price per unit can have at most 2 decimal places.");
            }
            if (price.compareTo(MAX_PRICE) > 0) {
                errors.add("Price per unit exceeds maximum allowed amount (" + MAX_PRICE + ").");
            }
        }

        return errors;
    }
}
