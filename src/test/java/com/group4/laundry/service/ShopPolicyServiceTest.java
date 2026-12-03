package com.group4.laundry.service;

import com.group4.laundry.model.ShopPolicy;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShopPolicyServiceTest {
    private ShopPolicy policy(String name, int free, int reminder, String fee, int review) {
        return new ShopPolicy(0, name, free, reminder, fee == null ? null : new BigDecimal(fee), review);
    }

    @Test void normalizesNameAndMoney() {
        var result = ShopPolicyService.validate(policy("  Standard  ", 0, 0, "10", 0));
        assertEquals("Standard", result.name());
        assertEquals(new BigDecimal("10.00"), result.storageFeePerDay());
    }

    @Test void rejectsInvalidEditorValues() {
        ShopPolicy[] invalid = {null, policy(null, 0, 0, "0", 0), policy(" ", 0, 0, "0", 0),
            policy("x".repeat(101), 0, 0, "0", 0), policy("Test", -1, 0, "0", 0),
            policy("Test", 0, -1, "0", 0), policy("Test", 0, 0, "0", -1),
            policy("Test", 0, 0, null, 0), policy("Test", 0, 0, "-0.01", 0),
            policy("Test", 0, 0, "1.234", 0), policy("Test", 0, 0, "100000000", 0)};
        for (var value : invalid) assertThrows(IllegalArgumentException.class,
                () -> ShopPolicyService.validate(value));
    }

    @Test void acceptsDatabaseBoundariesAndIndependentThresholds() {
        assertNotNull(ShopPolicyService.validate(policy("x".repeat(100), Integer.MAX_VALUE,
                0, "99999999.99", 1)));
        assertEquals(new BigDecimal("0.00"), ShopPolicyService.validate(
                policy("Zero", 0, 0, "0", 0)).storageFeePerDay());
    }

    @Test void rejectsUpdateWithoutMatchingSelectionBeforeConnecting() {
        var service = new ShopPolicyService();
        var value = policy("Test", 0, 0, "0", 0);
        assertThrows(IllegalArgumentException.class, () -> service.update(value, null));
        assertThrows(IllegalArgumentException.class, () -> service.update(value, value));
    }
}
