
package com.group4.laundry;

import com.group4.laundry.service.BillingService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class BillingServiceTest {

    // TEST 1
    @Test
    public void testCalculateServiceCharge() {
        assertEquals(new BigDecimal("300.00"),
                BillingService.calculateServiceCharge(
                        new BigDecimal("5"),
                        new BigDecimal("60.00")));
    }

    // TEST 2
    @Test
    public void testCalculateAddOnCharge() {
        assertEquals(new BigDecimal("30.00"),
                BillingService.calculateAddOnCharge(
                        2, new BigDecimal("15.00")));
    }

    // TEST 3
    @Test
    public void testCalculateTotal() {
        assertEquals(new BigDecimal("330.00"),
                BillingService.calculateTotal(
                        new BigDecimal("300.00"),
                        new BigDecimal("30.00"),
                        BigDecimal.ZERO));
    }

    // TEST 4
    @Test
    public void testMultipleServiceLines() {
        BigDecimal service1 =
                BillingService.calculateServiceCharge(
                        new BigDecimal("5"),
                        new BigDecimal("60.00"));

        BigDecimal service2 =
                BillingService.calculateServiceCharge(
                        new BigDecimal("3"),
                        new BigDecimal("80.00"));

        BigDecimal extra1 =
                BillingService.calculateAddOnCharge(
                        2, new BigDecimal("15.00"));

        BigDecimal extra2 =
                BillingService.calculateAddOnCharge(
                        1, new BigDecimal("20.00"));

        assertEquals(new BigDecimal("590.00"),
                BillingService.calculateTotal(
                        service1.add(service2),
                        extra1.add(extra2),
                        BigDecimal.ZERO));
    }

    // TEST 5
    @Test
    public void testTotalWithStorageFee() {
        assertEquals(new BigDecimal("630.00"),
                BillingService.calculateTotal(
                        new BigDecimal("540.00"),
                        new BigDecimal("50.00"),
                        new BigDecimal("40.00")));
    }

    // TEST 6
    @Test
    public void testZeroWeight() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.calculateServiceCharge(
                        BigDecimal.ZERO,
                        new BigDecimal("60.00")));
    }

    // TEST 7
    @Test
    public void testNegativeWeight() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.calculateServiceCharge(
                        new BigDecimal("-5"),
                        new BigDecimal("60.00")));
    }

    // TEST 8
    @Test
    public void testZeroQuantity() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.calculateAddOnCharge(
                        0, new BigDecimal("15.00")));
    }

    // TEST 9
    @Test
    public void testNegativeQuantity() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.calculateAddOnCharge(
                        -2, new BigDecimal("15.00")));
    }

    // TEST 10
    @Test
    public void testNegativeServicePrice() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.calculateServiceCharge(
                        new BigDecimal("5"),
                        new BigDecimal("-60.00")));
    }

    // TEST 11
    @Test
    public void testNegativeAddOnPrice() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.calculateAddOnCharge(
                        2, new BigDecimal("-15.00")));
    }

    // TEST 12
    @Test
    public void testMonetaryRounding() {
        assertEquals(new BigDecimal("1.01"),
                BillingService.calculateServiceCharge(
                        new BigDecimal("1.005"),
                        new BigDecimal("1.00")));
    }

    // TEST 13
    @Test
    public void testWeightWithinCapacity() {
        assertDoesNotThrow(() ->
                BillingService.validateLoadCapacity(
                        new BigDecimal("5"),
                        new BigDecimal("8")));
    }

    // TEST 14
    @Test
    public void testWeightEqualToCapacity() {
        assertDoesNotThrow(() ->
                BillingService.validateLoadCapacity(
                        new BigDecimal("8"),
                        new BigDecimal("8")));
    }

    // TEST 15
    @Test
    public void testWeightExceedsCapacity() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.validateLoadCapacity(
                        new BigDecimal("10"),
                        new BigDecimal("8")));
    }

    // TEST 16
    @Test
    public void testZeroCapacity() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.validateLoadCapacity(
                        new BigDecimal("5"),
                        BigDecimal.ZERO));
    }

    // TEST 17
    @Test
    public void testNegativeCapacity() {
        assertThrows(IllegalArgumentException.class, () ->
                BillingService.validateLoadCapacity(
                        new BigDecimal("5"),
                        new BigDecimal("-8")));
    }

    // TEST 18
    @Test
    public void testServiceChargeWithCapacity() {
        assertEquals(new BigDecimal("300.00"),
                BillingService.calculateServiceCharge(
                        new BigDecimal("5"),
                        new BigDecimal("60.00"),
                        new BigDecimal("8")));
    }
}
