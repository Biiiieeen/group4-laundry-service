
package com.group4.laundry.dao;

import com.group4.laundry.config.DatabaseConnection;
import com.group4.laundry.model.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles database operations for laundry services.
 * Member - GHAB
 */
public final class ServiceDAO {

    // Retrieve all services
    public List<Service> getAllServices() throws SQLException {

        String sql = """
                SELECT service_id, service_name,
                       price_per_kg, max_kg_per_load
                FROM services
                ORDER BY service_name, service_id
                """;

        List<Service> services = new ArrayList<>();

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                services.add(mapService(rs));
            }
        }

        return services;
    }

    // Search services by name
    public List<Service> searchServices(String keyword)
            throws SQLException {

        String sql = """
                SELECT service_id, service_name,
                       price_per_kg, max_kg_per_load
                FROM services
                WHERE service_name LIKE ?
                ORDER BY service_name, service_id
                """;

        List<Service> services = new ArrayList<>();

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, "%" + keyword + "%");

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    services.add(mapService(rs));
                }
            }
        }

        return services;
    }

    // Add a new service
    public boolean addService(Service service)
            throws SQLException {

        String sql = """
                INSERT INTO services
                (service_name, price_per_kg, max_kg_per_load)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, service.getServiceName());
            stmt.setBigDecimal(2, service.getPricePerKg());
            stmt.setBigDecimal(3, service.getMaxKgPerLoad());

            return stmt.executeUpdate() > 0;
        }
    }

    // Update an existing service
    public boolean updateService(Service service)
            throws SQLException {

        String sql = """
                UPDATE services
                SET service_name = ?,
                    price_per_kg = ?,
                    max_kg_per_load = ?
                WHERE service_id = ?
                """;

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, service.getServiceName());
            stmt.setBigDecimal(2, service.getPricePerKg());
            stmt.setBigDecimal(3, service.getMaxKgPerLoad());
            stmt.setInt(4, service.getServiceId());

            return stmt.executeUpdate() > 0;
        }
    }

    // Check whether a service is referenced by orders
    public boolean isServiceInUse(int serviceId)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM order_details
                WHERE service_id = ?
                LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, serviceId);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Delete an unreferenced service
    public boolean deleteService(int serviceId)
            throws SQLException {

        if (isServiceInUse(serviceId)) {
            throw new IllegalStateException(
                    "Cannot delete this service because "
                    + "existing orders are using this service.");
        }

        String sql = """
                DELETE FROM services
                WHERE service_id = ?
                """;

        try (Connection conn = DatabaseConnection.open();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, serviceId);

            return stmt.executeUpdate() > 0;

        } catch (SQLException ex) {

            // MySQL foreign key restriction
            if (ex.getErrorCode() == 1451) {
                throw new IllegalStateException(
                        "Cannot delete a service referenced "
                        + "by existing orders.", ex);
            }

            throw ex;
        }
    }

    // Convert a database record into a Service object
    private Service mapService(ResultSet rs)
            throws SQLException {

        return new Service(
                rs.getInt("service_id"),
                rs.getString("service_name"),
                rs.getBigDecimal("price_per_kg"),
                rs.getBigDecimal("max_kg_per_load")
        );
    }
}
