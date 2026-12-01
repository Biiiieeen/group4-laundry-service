
package com.group4.laundry.service;

import com.group4.laundry.model.AddOnSelection;
import java.math.BigDecimal;

/**
 * Validates add-on selections for laundry orders.
 * Member 5 - SHANAIAH
 */
public final class AddOnValidationService {

    private AddOnValidationService() {
    }

    // Validate whether an add-on is currently active.
    public static void validateActiveAddOn(boolean isActive) {

        if (!isActive) {
            throw new IllegalArgumentException(
                    "This add-on is currently unavailable.");
        }
    }

    // Validate the selected quantity.
    public static void validateQuantity(int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }
    }

    // Create a validated add-on selection.
    public static AddOnSelection createSelection(
            int addOnId,
            String addOnName,
            String unitLabel,
            int quantity,
            BigDecimal unitPrice,
            boolean isActive) {

        validateActiveAddOn(isActive);
        validateQuantity(quantity);

        return new AddOnSelection(
                addOnId,
                addOnName,
                unitLabel,
                quantity,
                unitPrice
        );
    }

    // Calculate the amount of a selected add-on.
    public static BigDecimal calculateSelectionAmount(
            AddOnSelection selection) {

        if (selection == null) {
            throw new IllegalArgumentException(
                    "Add-on selection is required.");
        }

        return BillingService.calculateAddOnCharge(
                selection.getQuantity(),
                selection.getUnitPrice()
        );
    }
}
