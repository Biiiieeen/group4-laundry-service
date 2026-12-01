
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
}
