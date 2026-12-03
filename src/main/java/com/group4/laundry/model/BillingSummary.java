
package com.group4.laundry.model;

import com.group4.laundry.service.BillingService;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Represents the billing summary of a laundry order.
 * Member 5 - SHANAIAH
 */
public final class BillingSummary {

    private final BigDecimal serviceSubtotal;
    private final BigDecimal addOnSubtotal;
    private final BigDecimal storageFee;
    private final BigDecimal totalAmount;

    public BillingSummary(
            BigDecimal serviceSubtotal,
            BigDecimal addOnSubtotal,
            BigDecimal storageFee) {

        this.serviceSubtotal = validateAmount(
                serviceSubtotal, "Service subtotal");

        this.addOnSubtotal = validateAmount(
                addOnSubtotal, "Add-on subtotal");

        this.storageFee = validateAmount(
                storageFee, "Storage fee");

        this.totalAmount = BillingService.calculateTotal(
                this.serviceSubtotal,
                this.addOnSubtotal,
                this.storageFee
        );
    }

    private static BigDecimal validateAmount(
            BigDecimal amount,
            String fieldName) {

        if (amount == null) {
            throw new IllegalArgumentException(
                    fieldName + " is required.");
        }

        if (amount.signum() < 0) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be negative.");
        }

        return amount.setScale(
                2, RoundingMode.HALF_UP);
    }

    public BigDecimal getServiceSubtotal() {
        return serviceSubtotal;
    }

    public BigDecimal getAddOnSubtotal() {
        return addOnSubtotal;
    }

    public BigDecimal getStorageFee() {
        return storageFee;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    @Override
    public String toString() {
        return "Service Subtotal: " + serviceSubtotal
                + "\nAdd-on Subtotal: " + addOnSubtotal
                + "\nStorage Fee: " + storageFee
                + "\nTotal Amount: " + totalAmount;
    }
}
