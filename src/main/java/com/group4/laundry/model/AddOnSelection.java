
package com.group4.laundry.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Represents an add-on selected for a laundry service line.
 * Member 5 - SHANAIAH
 */
public final class AddOnSelection {

    private final int addOnId;
    private final String addOnName;
    private final String unitLabel;
    private final int quantity;
    private final BigDecimal unitPrice;

    public AddOnSelection(
            int addOnId,
            String addOnName,
            String unitLabel,
            int quantity,
            BigDecimal unitPrice) {

        if (addOnId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid add-on ID.");
        }

        if (addOnName == null || addOnName.isBlank()) {
            throw new IllegalArgumentException(
                    "Add-on name is required.");
        }

        if (unitLabel == null || unitLabel.isBlank()) {
            throw new IllegalArgumentException(
                    "Unit label is required.");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Unit price cannot be negative.");
        }

        BigDecimal savedPrice;

        try {
            savedPrice = unitPrice.setScale(
                    2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Unit price must have at most two decimal places.");
        }

        if (savedPrice.precision() > 10) {
            throw new IllegalArgumentException(
                    "Unit price exceeds the database limit.");
        }

        this.addOnId = addOnId;
        this.addOnName = addOnName.trim();
        this.unitLabel = unitLabel.trim();
        this.quantity = quantity;
        this.unitPrice = savedPrice;
    }

    public int getAddOnId() {
        return addOnId;
    }

    public String getAddOnName() {
        return addOnName;
    }

    public String getUnitLabel() {
        return unitLabel;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    @Override
    public String toString() {
        return addOnName + " x " + quantity
                + " " + unitLabel;
    }
}
