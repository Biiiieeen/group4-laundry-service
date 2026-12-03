
package com.group4.laundry;

import com.group4.laundry.model.AddOnSelection;
import com.group4.laundry.service.AddOnValidationService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class AddOnValidationServiceTest {

    // TEST 1: Accept an active add-on.
    @Test
    public void testActiveAddOn() {
        assertDoesNotThrow(() ->
                AddOnValidationService.validateActiveAddOn(true));
    }

    // TEST 2: Reject an inactive add-on.
    @Test
    public void testInactiveAddOn() {
        assertThrows(IllegalArgumentException.class, () ->
                AddOnValidationService.validateActiveAddOn(false));
    }

    // TEST 3: Accept a valid quantity.
    @Test
    public void testValidQuantity() {
        assertDoesNotThrow(() ->
                AddOnValidationService.validateQuantity(2));
    }

    // TEST 4: Reject zero quantity.
    @Test
    public void testZeroQuantity() {
        assertThrows(IllegalArgumentException.class, () ->
                AddOnValidationService.validateQuantity(0));
    }

    // TEST 5: Reject negative quantity.
    @Test
    public void testNegativeQuantity() {
        assertThrows(IllegalArgumentException.class, () ->
                AddOnValidationService.validateQuantity(-2));
    }

    // TEST 6: Create a valid add-on selection.
    @Test
    public void testCreateValidSelection() {
        AddOnSelection selection =
                AddOnValidationService.createSelection(
                        1,
                        "Fabric Conditioner",
                        "Sachet",
                        2,
                        new BigDecimal("15.00"),
                        true);

        assertEquals(1, selection.getAddOnId());
        assertEquals("Fabric Conditioner",
                selection.getAddOnName());
        assertEquals("Sachet", selection.getUnitLabel());
        assertEquals(2, selection.getQuantity());
        assertEquals(new BigDecimal("15.00"),
                selection.getUnitPrice());
    }

    // TEST 7: Reject an inactive add-on selection.
    @Test
    public void testCreateInactiveSelection() {
        assertThrows(IllegalArgumentException.class, () ->
                AddOnValidationService.createSelection(
                        1,
                        "Fabric Conditioner",
                        "Sachet",
                        2,
                        new BigDecimal("15.00"),
                        false));
    }

    // TEST 8: Calculate the selected add-on amount.
    @Test
    public void testCalculateSelectionAmount() {
        AddOnSelection selection =
                AddOnValidationService.createSelection(
                        1,
                        "Fabric Conditioner",
                        "Sachet",
                        2,
                        new BigDecimal("15.00"),
                        true);

        assertEquals(new BigDecimal("30.00"),
                AddOnValidationService
                        .calculateSelectionAmount(selection));
    }

    // TEST 9: Reject a missing selection.
    @Test
    public void testNullSelection() {
        assertThrows(IllegalArgumentException.class, () ->
                AddOnValidationService
                        .calculateSelectionAmount(null));
    }

    // TEST 10: Reject a negative unit price.
    @Test
    public void testNegativeUnitPrice() {
        assertThrows(IllegalArgumentException.class, () ->
                AddOnValidationService.createSelection(
                        1,
                        "Fabric Conditioner",
                        "Sachet",
                        2,
                        new BigDecimal("-15.00"),
                        true));
    }
}
