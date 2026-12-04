package com.group4.laundry.dao;

import com.group4.laundry.config.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;

/** Read-only order counts. Revenue requires a separate payment data source. */
public final class DashboardDAO {
    public record Summary(long ordersToday, long processing, long ready) { }

    public Summary loadSummary(LocalDate day) throws SQLException {
        String sql = "SELECT COALESCE(SUM(CASE WHEN order_date >= ? AND order_date < ? THEN 1 ELSE 0 END),0) AS today, "
                + "COALESCE(SUM(CASE WHEN status IN ('WASHING','DRYING','FOLDING') THEN 1 ELSE 0 END),0) AS processing, "
                + "COALESCE(SUM(CASE WHEN status='READY' THEN 1 ELSE 0 END),0) AS ready FROM orders";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(day.atStartOfDay()));
            statement.setTimestamp(2, Timestamp.valueOf(day.plusDays(1).atStartOfDay()));
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) throw new SQLException("Dashboard summary is unavailable.");
                return new Summary(rows.getLong("today"), rows.getLong("processing"), rows.getLong("ready"));
            }
        }
    }
}
