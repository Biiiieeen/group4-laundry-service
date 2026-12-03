
package com.group4.laundry.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Calculates storage fees for unclaimed laundry orders.
 * Member 5 - SHANAIAH
 */
public final class StorageFeeService {

    private StorageFeeService() {
    }

    // Calculate the number of chargeable storage days.
    public static long calculateChargeableDays(
            LocalDateTime readyAt,
            LocalDateTime endAt,
            int freeStorageDays) {

        if (readyAt == null || endAt == null) {
            throw new IllegalArgumentException(
                    "Ready date and end date are required.");
        }

        if (freeStorageDays < 0) {
            throw new IllegalArgumentException(
                    "Free storage days cannot be negative.");
        }

        if (endAt.isBefore(readyAt)) {
            throw new IllegalArgumentException(
                    "End date cannot be before the ready date.");
        }

        long totalDays = ChronoUnit.DAYS.between(
                readyAt.toLocalDate(),
                endAt.toLocalDate());

        return Math.max(0, totalDays - freeStorageDays);
    }

    // Calculate the storage fee.
    public static BigDecimal calculateStorageFee(
            LocalDateTime readyAt,
            LocalDateTime endAt,
            int freeStorageDays,
            BigDecimal dailyStorageFee) {

        if (dailyStorageFee == null
                || dailyStorageFee.signum() < 0) {
            throw new IllegalArgumentException(
                    "Daily storage fee cannot be negative or missing.");
        }

        long chargeableDays = calculateChargeableDays(
                readyAt,
                endAt,
                freeStorageDays);

        return dailyStorageFee
                .multiply(BigDecimal.valueOf(chargeableDays))
                .setScale(2, RoundingMode.HALF_UP);
    }

    // Calculate storage fees according to order status.
    public static BigDecimal calculateOrderStorageFee(
            String status,
            LocalDateTime readyAt,
            LocalDateTime claimedAt,
            LocalDateTime currentTime,
            int freeStorageDays,
            BigDecimal dailyStorageFee) {

        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException(
                    "Order status is required.");
        }

        switch (status.toUpperCase(java.util.Locale.ROOT)) {

            case "PENDING":
            case "WASHING":
            case "DRYING":
            case "FOLDING":
            case "CANCELLED":
            case "PROCESSING":
                return new BigDecimal("0.00");

            case "READY":
                return calculateStorageFee(
                        readyAt,
                        currentTime,
                        freeStorageDays,
                        dailyStorageFee);

            case "CLAIMED":
                return calculateStorageFee(
                        readyAt,
                        claimedAt,
                        freeStorageDays,
                        dailyStorageFee);

            default:
                throw new IllegalArgumentException(
                        "Invalid order status: " + status);
        }
    }
}
