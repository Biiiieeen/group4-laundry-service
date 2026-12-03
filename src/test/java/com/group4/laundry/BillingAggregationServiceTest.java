
package com.group4.laundry;

import com.group4.laundry.model.AddOnSelection;
import com.group4.laundry.model.BillingSummary;
import com.group4.laundry.service.BillingAggregationService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class BillingAggregationServiceTest {

    // TEST 1: Calculate multiple service charges.
    @Test
    public void testServiceSubtotal() {

        List<BigDecimal> charges = List.of(
                new BigDecimal("300.00"),
                new BigDecimal("240.00"));

        assertEquals(new BigDecimal("540.00"),
                BillingAggregationService
                        .calculateServiceSubtotal(charges));
    }

    // TEST 2: Calculate multiple add-on charges.
    @Test
    public void testAddOnSubtotal() {

        List<AddOnSelection> selections = List.of(
                new AddOnSelection(
                        1, "Fabric Conditioner", "Sachet",
                        2, new BigDecimal("15.00")),

                new AddOnSelection(
                        2, "Detergent", "Sachet",
                        1, new BigDecimal("20.00")));

        assertEquals(new BigDecimal("50.00"),
                BillingAggregationService
                        .calculateAddOnSubtotal(selections));
    }

    // TEST 3: Allow orders without add-ons.
    @Test
    public void testEmptyAddOnList() {

        assertEquals(new BigDecimal("0.00"),
                BillingAggregationService
                        .calculateAddOnSubtotal(List.of()));
    }

    // TEST 4: Reject orders without service lines.
    @Test
    public void testEmptyServiceList() {

        assertThrows(IllegalArgumentException.class, () ->
                BillingAggregationService
                        .calculateServiceSubtotal(List.of()));
    }

    // TEST 5: Reject a missing service list.
    @Test
    public void testNullServiceList() {

        assertThrows(IllegalArgumentException.class, () ->
                BillingAggregationService
                        .calculateServiceSubtotal(null));
    }

    // TEST 6: Reject negative service charges.
    @Test
    public void testNegativeServiceCharge() {

        assertThrows(IllegalArgumentException.class, () ->
                BillingAggregationService
                        .calculateServiceSubtotal(
                                List.of(new BigDecimal("-300.00"))));
    }

    // TEST 7: Reject a missing add-on list.
    @Test
    public void testNullAddOnList() {

        assertThrows(IllegalArgumentException.class, () ->
                BillingAggregationService
                        .calculateAddOnSubtotal(null));
    }

    // TEST 8: Generate a complete billing summary.
    @Test
    public void testCompleteBillingSummary() {

        List<BigDecimal> charges = List.of(
                new BigDecimal("300.00"),
                new BigDecimal("240.00"));

        List<AddOnSelection> selections = List.of(
                new AddOnSelection(
                        1, "Fabric Conditioner", "Sachet",
                        2, new BigDecimal("15.00")),

                new AddOnSelection(
                        2, "Detergent", "Sachet",
                        1, new BigDecimal("20.00")));

        BillingSummary summary =
                BillingAggregationService.generateBillingSummary(
                        charges,
                        selections,
                        new BigDecimal("40.00"));

        assertEquals(new BigDecimal("540.00"),
                summary.getServiceSubtotal());

        assertEquals(new BigDecimal("50.00"),
                summary.getAddOnSubtotal());

        assertEquals(new BigDecimal("40.00"),
                summary.getStorageFee());

        assertEquals(new BigDecimal("630.00"),
                summary.getTotalAmount());
    }

    // TEST 9: Generate a service-only billing summary.
    @Test
    public void testServiceOnlyBilling() {

        BillingSummary summary =
                BillingAggregationService.generateBillingSummary(
                        List.of(new BigDecimal("300.00")),
                        List.of(),
                        BigDecimal.ZERO);

        assertEquals(new BigDecimal("300.00"),
                summary.getTotalAmount());
    }

    // TEST 10: Reject negative storage fees.
    @Test
    public void testNegativeStorageFee() {

        assertThrows(IllegalArgumentException.class, () ->
                BillingAggregationService.generateBillingSummary(
                        List.of(new BigDecimal("300.00")),
                        List.of(),
                        new BigDecimal("-40.00")));
    }
}
