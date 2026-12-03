package com.group4.laundry.dao;

import com.group4.laundry.config.DatabaseConnection;
import com.group4.laundry.model.AddOn;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AddOnDao {

    public List<AddOn> findAll() throws SQLException {
        String sql = "SELECT add_on_id, add_on_name, unit_label, price_per_unit, is_active " +
                     "FROM add_ons ORDER BY add_on_name ASC, add_on_id ASC";
        List<AddOn> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<AddOn> findActive() throws SQLException {
        String sql = "SELECT add_on_id, add_on_name, unit_label, price_per_unit, is_active " +
                     "FROM add_ons WHERE is_active = 1 ORDER BY add_on_name ASC";
        List<AddOn> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<AddOn> search(String keyword) throws SQLException {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = "SELECT add_on_id, add_on_name, unit_label, price_per_unit, is_active " +
                     "FROM add_ons " +
                     "WHERE add_on_name LIKE ? OR unit_label LIKE ? " +
                     "ORDER BY add_on_name ASC, add_on_id ASC";
        List<AddOn> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public AddOn findById(int addOnId) throws SQLException {
        String sql = "SELECT add_on_id, add_on_name, unit_label, price_per_unit, is_active " +
                     "FROM add_ons WHERE add_on_id = ?";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addOnId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public boolean existsByName(String addOnName, Integer excludeId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT 1 FROM add_ons WHERE LOWER(TRIM(add_on_name)) = LOWER(TRIM(?))");
        if (excludeId != null) {
            sql.append(" AND add_on_id <> ?");
        }
        sql.append(" LIMIT 1");

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setString(1, addOnName);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(AddOn addOn) throws SQLException {
        String sql = "INSERT INTO add_ons (add_on_name, unit_label, price_per_unit, is_active) " +
                     "VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, addOn.getAddOnName());
            ps.setString(2, addOn.getUnitLabel());
            ps.setBigDecimal(3, addOn.getPricePerUnit());
            ps.setInt(4, addOn.isActive() ? 1 : 0);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        int id = keys.getInt(1);
                        addOn.setAddOnId(id);
                        return id;
                    }
                }
            }
        }
        return -1;
    }

    public boolean update(AddOn addOn) throws SQLException {
        if (addOn.getAddOnId() == null) {
            return false;
        }
        String sql = "UPDATE add_ons " +
                     "SET add_on_name = ?, unit_label = ?, price_per_unit = ?, is_active = ? " +
                     "WHERE add_on_id = ?";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, addOn.getAddOnName());
            ps.setString(2, addOn.getUnitLabel());
            ps.setBigDecimal(3, addOn.getPricePerUnit());
            ps.setInt(4, addOn.isActive() ? 1 : 0);
            ps.setInt(5, addOn.getAddOnId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean setActive(int addOnId, boolean active) throws SQLException {
        String sql = "UPDATE add_ons SET is_active = ? WHERE add_on_id = ?";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, addOnId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean isReferencedInOrders(int addOnId) throws SQLException {
        String sql = "SELECT 1 FROM order_detail_add_ons WHERE add_on_id = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addOnId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean deleteIfUnused(int addOnId) throws SQLException {
        if (isReferencedInOrders(addOnId)) {
            return false;
        }
        String sql = "DELETE FROM add_ons WHERE add_on_id = ?";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addOnId);
            return ps.executeUpdate() > 0;
        }
    }

    private AddOn mapRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("add_on_id");
        String name = rs.getString("add_on_name");
        String unit = rs.getString("unit_label");
        BigDecimal price = rs.getBigDecimal("price_per_unit");
        boolean active = rs.getInt("is_active") == 1;
        return new AddOn(id, name, unit, price, active);
    }
}
