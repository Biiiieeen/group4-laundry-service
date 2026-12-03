
package com.group4.laundry.dao;

import com.group4.laundry.config.DatabaseConnection;
import com.group4.laundry.model.AddOnSelection;
import com.group4.laundry.service.AddOnValidationService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles database operations related to billing.
 * Member 5 - SHANAIAH
 */
public final class BillingDAO {

    // Retrieve all active add-ons from the database.
    public List<AddOnSelection> getActiveAddOns()
            throws SQLException {

        String sql = """
                SELECT add_on_id,
                       add_on_name,
                       unit_label,
                       price_per_unit,
                       is_active
                FROM add_ons
                WHERE is_active = 1
                ORDER BY add_on_name
                """;

        List<AddOnSelection> addOns = new ArrayList<>();

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                AddOnSelection selection =
                        AddOnValidationService.createSelection(
                                rs.getInt("add_on_id"),
                                rs.getString("add_on_name"),
                                rs.getString("unit_label"),
                                1,
                                rs.getBigDecimal("price_per_unit"),
                                rs.getBoolean("is_active"));

                addOns.add(selection);
            }
        }

        return addOns;
    }

    // Retrieve and validate a specific add-on selection.
    public AddOnSelection getAddOnSelection(
            int addOnId,
            int quantity) throws SQLException {

        if (addOnId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid add-on ID.");
        }

        AddOnValidationService.validateQuantity(quantity);

        String sql = """
                SELECT add_on_id,
                       add_on_name,
                       unit_label,
                       price_per_unit,
                       is_active
                FROM add_ons
                WHERE add_on_id = ?
                """;

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, addOnId);

            try (ResultSet rs = stmt.executeQuery()) {

                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "Add-on does not exist.");
                }

                return AddOnValidationService.createSelection(
                        rs.getInt("add_on_id"),
                        rs.getString("add_on_name"),
                        rs.getString("unit_label"),
                        quantity,
                        rs.getBigDecimal("price_per_unit"),
                        rs.getBoolean("is_active"));
            }
        }
    }

    public java.math.BigDecimal getSavedOrderTotal(int orderId) throws SQLException {
        String sql = "SELECT o.*, NOW() AS current_time_shop, "
            + "COALESCE((SELECT SUM(ROUND(d.weight_kg*d.unit_price,2)) FROM order_details d WHERE d.order_id=o.order_id),0) AS service_total, "
            + "COALESCE((SELECT SUM(a.quantity*a.unit_price) FROM order_detail_add_ons a JOIN order_details d ON d.detail_id=a.detail_id WHERE d.order_id=o.order_id),0) AS extra_total FROM orders o WHERE o.order_id=?";
        try(Connection conn=DatabaseConnection.open(); PreparedStatement ps=conn.prepareStatement(sql)) {
            ps.setInt(1,orderId);
            try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) throw new SQLException("Order not found");
                var ready=rs.getTimestamp("ready_at"); var claimed=rs.getTimestamp("claimed_at");
                var fee=com.group4.laundry.service.StorageFeeService.calculateOrderStorageFee(rs.getString("status"),
                    ready==null?null:ready.toLocalDateTime(), claimed==null?null:claimed.toLocalDateTime(),
                    rs.getTimestamp("current_time_shop").toLocalDateTime(), rs.getInt("free_days_of_ready"), rs.getBigDecimal("fee_per_day_if_ready"));
                return com.group4.laundry.service.BillingService.calculateTotal(rs.getBigDecimal("service_total"),rs.getBigDecimal("extra_total"),fee);
            }
        }
    }
}
