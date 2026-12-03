
package com.group4.laundry.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Shared billing calculations for Orders and Processing.
 * Member 5 - SHANAIAH
 */
public final class BillingService {

    private BillingService() {
    }

    // Round monetary values to two decimal places.
    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    // Validate laundry weight against maximum load capacity.
    public static void validateLoadCapacity(
            BigDecimal weightKg,
            BigDecimal maxCapacityKg) {

        if (weightKg == null || weightKg.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Weight must be greater than zero.");
        }

        if (maxCapacityKg == null
                || maxCapacityKg.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Load capacity must be greater than zero.");
        }

        if (weightKg.compareTo(maxCapacityKg) > 0) {
            throw new IllegalArgumentException(
                    "Weight exceeds the maximum load capacity of "
                    + maxCapacityKg.toPlainString() + " kg.");
        }
    }

    // Calculate the charge for one laundry service line.
    public static BigDecimal calculateServiceCharge(
            BigDecimal weightKg,
            BigDecimal pricePerKg) {

        if (weightKg == null || weightKg.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Weight must be greater than zero.");
        }

        if (pricePerKg == null || pricePerKg.signum() < 0) {
            throw new IllegalArgumentException(
                    "Service price cannot be negative.");
        }

        return money(weightKg.multiply(pricePerKg));
    }

    // Calculate service charge with capacity validation.
    public static BigDecimal calculateServiceCharge(
            BigDecimal weightKg,
            BigDecimal pricePerKg,
            BigDecimal maxCapacityKg) {

        validateLoadCapacity(weightKg, maxCapacityKg);

        return calculateServiceCharge(weightKg, pricePerKg);
    }

    // Calculate the charge for one selected add-on.
    public static BigDecimal calculateAddOnCharge(
            int quantity,
            BigDecimal unitPrice) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Add-on price cannot be negative.");
        }

        return money(
                unitPrice.multiply(BigDecimal.valueOf(quantity))
        );
    }

    // Calculate the final order total.
    public static BigDecimal calculateTotal(
            BigDecimal serviceSubtotal,
            BigDecimal addOnSubtotal,
            BigDecimal storageFee) {

        if (serviceSubtotal == null
                || addOnSubtotal == null
                || storageFee == null) {
            throw new IllegalArgumentException(
                    "Billing amounts are required.");
        }

        if (serviceSubtotal.signum() < 0
                || addOnSubtotal.signum() < 0
                || storageFee.signum() < 0) {
            throw new IllegalArgumentException(
                    "Billing amounts cannot be negative.");
        }

        return money(
                serviceSubtotal
                        .add(addOnSubtotal)
                        .add(storageFee)
        );
    }
}
