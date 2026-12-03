
package com.group4.laundry;

import com.group4.laundry.service.StorageFeeService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class StorageFeeServiceTest {

    private static final LocalDateTime READY_AT =
            LocalDateTime.of(2026, 11, 20, 10, 0);

    private static final int FREE_DAYS = 3;

    private static final BigDecimal DAILY_FEE =
            new BigDecimal("20.00");

    // TEST 1: No charge on the ready date.
    @Test
    public void testSameDayPickup() {

        assertEquals(new BigDecimal("0.00"),
                StorageFeeService.calculateStorageFee(
                        READY_AT,
                        READY_AT.plusHours(2),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 2: No charge within the free period.
    @Test
    public void testWithinFreePeriod() {

        assertEquals(new BigDecimal("0.00"),
                StorageFeeService.calculateStorageFee(
                        READY_AT,
                        READY_AT.plusDays(2),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 3: No charge on the last free day.
    @Test
    public void testExactFreePeriod() {

        assertEquals(new BigDecimal("0.00"),
                StorageFeeService.calculateStorageFee(
                        READY_AT,
                        READY_AT.plusDays(3),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 4: Charge one overdue day.
    @Test
    public void testOneOverdueDay() {

        assertEquals(new BigDecimal("20.00"),
                StorageFeeService.calculateStorageFee(
                        READY_AT,
                        READY_AT.plusDays(4),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 5: Charge multiple overdue days.
    @Test
    public void testMultipleOverdueDays() {

        assertEquals(new BigDecimal("60.00"),
                StorageFeeService.calculateStorageFee(
                        READY_AT,
                        READY_AT.plusDays(6),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 6: Verify chargeable day calculation.
    @Test
    public void testChargeableDays() {

        assertEquals(2L,
                StorageFeeService.calculateChargeableDays(
                        READY_AT,
                        READY_AT.plusDays(5),
                        FREE_DAYS));
    }

    // TEST 7: Pending orders have no storage fee.
    @Test
    public void testPendingOrder() {

        assertEquals(new BigDecimal("0.00"),
                StorageFeeService.calculateOrderStorageFee(
                        "Pending",
                        null,
                        null,
                        READY_AT.plusDays(10),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 8: Processing orders have no storage fee.
    @Test
    public void testProcessingOrder() {

        assertEquals(new BigDecimal("0.00"),
                StorageFeeService.calculateOrderStorageFee(
                        "Processing",
                        null,
                        null,
                        READY_AT.plusDays(10),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 9: Ready orders accumulate storage fees.
    @Test
    public void testReadyOrder() {

        assertEquals(new BigDecimal("40.00"),
                StorageFeeService.calculateOrderStorageFee(
                        "Ready",
                        READY_AT,
                        null,
                        READY_AT.plusDays(5),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 10: Claimed orders stop accumulating fees.
    @Test
    public void testClaimedOrder() {

        assertEquals(new BigDecimal("40.00"),
                StorageFeeService.calculateOrderStorageFee(
                        "Claimed",
                        READY_AT,
                        READY_AT.plusDays(5),
                        READY_AT.plusDays(15),
                        FREE_DAYS,
                        DAILY_FEE));
    }

    // TEST 11: Reject negative free storage days.
    @Test
    public void testNegativeFreeDays() {

        assertThrows(IllegalArgumentException.class, () ->
                StorageFeeService.calculateStorageFee(
                        READY_AT,
                        READY_AT.plusDays(5),
                        -1,
                        DAILY_FEE));
    }

    // TEST 12: Reject negative daily storage fees.
    @Test
    public void testNegativeDailyFee() {

        assertThrows(IllegalArgumentException.class, () ->
                StorageFeeService.calculateStorageFee(
                        READY_AT,
                        READY_AT.plusDays(5),
                        FREE_DAYS,
                        new BigDecimal("-20.00")));
    }
}
