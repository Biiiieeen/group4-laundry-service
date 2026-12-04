package com.group4.laundry.dao;

import com.group4.laundry.config.DatabaseConnection;
import com.group4.laundry.model.ShopPolicy;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Persistence for shop_policies only. Existing order snapshots are preserved. */
public final class ShopPolicyDAO {
    public List<ShopPolicy> findAll() throws SQLException {
        List<ShopPolicy> policies = new ArrayList<>();
        String sql = "SELECT policy_id, policy_name, free_storage_days, reminder_after_days, "
                + "storage_fee_per_day, review_after_days FROM shop_policies ORDER BY policy_id";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                policies.add(new ShopPolicy(rows.getInt("policy_id"), rows.getString("policy_name"),
                        rows.getInt("free_storage_days"), rows.getInt("reminder_after_days"),
                        rows.getBigDecimal("storage_fee_per_day"), rows.getInt("review_after_days")));
            }
        }
        return List.copyOf(policies);
    }

    public void insert(ShopPolicy policy) throws SQLException {
        String sql = "INSERT INTO shop_policies (policy_name, free_storage_days, reminder_after_days, "
                + "storage_fee_per_day, review_after_days) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, policy);
            if (statement.executeUpdate() != 1) throw new SQLException("Policy was not added.");
        }
    }

    public void update(ShopPolicy policy, ShopPolicy original) throws SQLException {
        String sql = "UPDATE shop_policies SET policy_name=?, free_storage_days=?, reminder_after_days=?, "
                + "storage_fee_per_day=?, review_after_days=? WHERE policy_id=? "
                + "AND policy_name <=> ? AND COALESCE(free_storage_days,0) = ? AND COALESCE(reminder_after_days,0) = ? "
                + "AND storage_fee_per_day <=> ? AND COALESCE(review_after_days,0) = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, policy);
            statement.setInt(6, policy.id());
            statement.setString(7, original.name());
            statement.setInt(8, original.freeStorageDays());
            statement.setInt(9, original.reminderAfterDays());
            statement.setBigDecimal(10, original.storageFeePerDay());
            statement.setInt(11, original.reviewAfterDays());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Policy changed or was removed. Refresh and select it again.");
            }
        }
    }

    private static void bind(PreparedStatement statement, ShopPolicy policy) throws SQLException {
        statement.setString(1, policy.name());
        statement.setInt(2, policy.freeStorageDays());
        statement.setInt(3, policy.reminderAfterDays());
        statement.setBigDecimal(4, policy.storageFeePerDay());
        statement.setInt(5, policy.reviewAfterDays());
    }
}
