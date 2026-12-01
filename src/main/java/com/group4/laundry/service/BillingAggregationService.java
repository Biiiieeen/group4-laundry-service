
package com.group4.laundry.service;

import com.group4.laundry.model.AddOnSelection;
import com.group4.laundry.model.BillingSummary;
import java.math.BigDecimal;
import java.util.List;

/**
 * Combines individual charges into an order billing summary.
 * Member 5 - SHANAIAH
 */
public final class BillingAggregationService {

    private BillingAggregationService() {
    }

    // Calculate the subtotal of all service lines.
    public static BigDecimal calculateServiceSubtotal(
            List<BigDecimal> serviceCharges) {

        if (serviceCharges == null
                || serviceCharges.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one service line is required.");
        }

        BigDecimal subtotal = new BigDecimal("0.00");

        for (BigDecimal charge : serviceCharges) {

            if (charge == null || charge.signum() < 0) {
                throw new IllegalArgumentException(
                        "Invalid service charge.");
            }

            subtotal = subtotal.add(
                    BillingService.calculateTotal(
                            charge,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO));
        }

        return subtotal;
    }

    // Calculate the subtotal of all selected add-ons.
    public static BigDecimal calculateAddOnSubtotal(
            List<AddOnSelection> selections) {

        if (selections == null) {
            throw new IllegalArgumentException(
                    "Add-on selection list is required.");
        }

        BigDecimal subtotal = new BigDecimal("0.00");

        for (AddOnSelection selection : selections) {

            BigDecimal amount =
                    AddOnValidationService
                            .calculateSelectionAmount(selection);

            subtotal = subtotal.add(amount);
        }

        return subtotal;
    }

    // Generate the complete billing summary.
    public static BillingSummary generateBillingSummary(
            List<BigDecimal> serviceCharges,
            List<AddOnSelection> selections,
            BigDecimal storageFee) {

        BigDecimal serviceSubtotal =
                calculateServiceSubtotal(serviceCharges);

        BigDecimal addOnSubtotal =
                calculateAddOnSubtotal(selections);

        return new BillingSummary(
                serviceSubtotal,
                addOnSubtotal,
                storageFee
        );
    }
}
