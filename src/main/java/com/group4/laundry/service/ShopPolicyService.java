package com.group4.laundry.service;

import com.group4.laundry.dao.ShopPolicyDAO;
import com.group4.laundry.model.ShopPolicy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;

/** Validates policy editor values before persistence. Timing thresholds are independent settings. */
public final class ShopPolicyService {
    private final ShopPolicyDAO dao = new ShopPolicyDAO();

    public List<ShopPolicy> listPolicies() throws SQLException { return dao.findAll(); }

    public void add(ShopPolicy policy) throws SQLException { dao.insert(validate(policy)); }

    public void update(ShopPolicy policy, ShopPolicy original) throws SQLException {
        if (original == null || policy.id() <= 0 || policy.id() != original.id()) {
            throw new IllegalArgumentException("Select a policy to update.");
        }
        dao.update(validate(policy), original);
    }

    public static ShopPolicy validate(ShopPolicy policy) {
        if (policy == null) throw new IllegalArgumentException("Enter policy details.");
        String name = policy.name() == null ? "" : policy.name().trim();
        if (name.isEmpty() || name.length() > 100) {
            throw new IllegalArgumentException("Policy name must contain 1 to 100 characters.");
        }
        if (policy.freeStorageDays() < 0 || policy.reminderAfterDays() < 0 || policy.reviewAfterDays() < 0) {
            throw new IllegalArgumentException("Day values must be zero or greater.");
        }
        BigDecimal fee = policy.storageFeePerDay();
        if (fee == null || fee.signum() < 0 || fee.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("Fee must be between 0.00 and 99999999.99.");
        }
        try {
            fee = fee.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Fee can have at most two decimal places.");
        }
        return new ShopPolicy(policy.id(), name, policy.freeStorageDays(), policy.reminderAfterDays(),
                fee, policy.reviewAfterDays());
    }
}
