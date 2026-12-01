package com.group4.laundry.dao;

import com.group4.laundry.config.DatabaseConnection;
import com.group4.laundry.model.ProcessingOrder;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ProcessingDAO {

    public List<ProcessingOrder> findOrders(String keyword, String statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT o.order_id, c.customer_name, o.order_date, o.status, " +
            "o.ready_at, o.claimed_at, o.free_days_of_ready, o.fee_per_day_if_ready " +
            "FROM orders o " +
            "JOIN customers c ON o.customer_id = c.customer_id " +
            "WHERE 1=1 "
        );

        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        boolean hasStatus = statusFilter != null && !statusFilter.equalsIgnoreCase("All");

        if (hasKeyword) {
            sql.append("AND (CAST(o.order_id AS CHAR) LIKE ? OR c.customer_name LIKE ?) ");
        }
        if (hasStatus) {
            sql.append("AND o.status = ? ");
        }
        sql.append("ORDER BY o.order_date DESC");

        List<ProcessingOrder> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            if (hasKeyword) {
                String pattern = "%" + keyword.trim() + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            if (hasStatus) {
                ps.setString(idx++, statusFilter);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Integer freeDays = rs.getObject("free_days_of_ready") != null
                            ? rs.getInt("free_days_of_ready") : null;
                    BigDecimal feePerDay = rs.getBigDecimal("fee_per_day_if_ready");

                    list.add(new ProcessingOrder(
                        rs.getInt("order_id"),
                        rs.getString("customer_name"),
                        toLocalDateTime(rs.getTimestamp("order_date")),
                        rs.getString("status"),
                        toLocalDateTime(rs.getTimestamp("ready_at")),
                        toLocalDateTime(rs.getTimestamp("claimed_at")),
                        freeDays,
                        feePerDay
                    ));
                }
            }
        }
        return list;
    }

    /** Advances intermediate stages only if current status matches. */
    public boolean updateStage(int orderId, String expectedCurrentStatus, String nextStatus) throws SQLException {
        String sql = "UPDATE orders SET status = ? WHERE order_id = ? AND status = ?";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nextStatus);
            ps.setInt(2, orderId);
            ps.setString(3, expectedCurrentStatus);
            return ps.executeUpdate() == 1;
        }
    }

    /** Atomically marks order READY, records ready_at, and snapshots shop_policies. */
    public boolean markReadyWithSnapshot(int orderId) throws SQLException {
        String sql =
            "UPDATE orders o " +
            "JOIN shop_policies p ON o.policy_id = p.policy_id " +
            "SET o.status = 'READY', " +
            "    o.ready_at = NOW(), " +
            "    o.free_days_of_ready = p.free_storage_days, " +
            "    o.fee_per_day_if_ready = p.storage_fee_per_day " +
            "WHERE o.order_id = ? AND o.status = 'FOLDING' AND o.ready_at IS NULL";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Records pickup (CLAIMED) only once when order is READY. */
    public boolean markClaimed(int orderId) throws SQLException {
        String sql =
            "UPDATE orders " +
            "SET status = 'CLAIMED', claimed_at = NOW() " +
            "WHERE order_id = ? AND status = 'READY' AND claimed_at IS NULL";
        try (Connection conn = DatabaseConnection.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            return ps.executeUpdate() == 1;
        }
    }

    private LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }
}
