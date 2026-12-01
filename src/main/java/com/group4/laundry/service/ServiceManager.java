
package com.group4.laundry.service;

import com.group4.laundry.dao.ServiceDAO;
import com.group4.laundry.model.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;

/**
 * Handles service validation and business logic.
 * Member - GHAB
 */
public final class ServiceManager {

    private final ServiceDAO serviceDAO = new ServiceDAO();

    private static final int MAX_NAME_LENGTH = 100;

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("99999999.99");

    private static final BigDecimal MAX_CAPACITY =
            new BigDecimal("999.99");

    // Retrieve all services
    public List<Service> getAllServices()
            throws SQLException {

        return serviceDAO.getAllServices();
    }

    // Search services
    public List<Service> searchServices(String keyword)
            throws SQLException {

        if (keyword == null || keyword.isBlank()) {
            return serviceDAO.getAllServices();
        }

        return serviceDAO.searchServices(keyword.strip());
    }

    // Add a new service
    public boolean addService(String name,
                              String price,
                              String capacity)
            throws SQLException {

        Service service = validateService(
                0, name, price, capacity);

        return serviceDAO.addService(service);
    }

    // Update an existing service
    public boolean updateService(int serviceId,
                                 String name,
                                 String price,
                                 String capacity)
            throws SQLException {

        validateServiceId(serviceId);

        Service service = validateService(
                serviceId, name, price, capacity);

        return serviceDAO.updateService(service);
    }

    // Delete an existing service
    public boolean deleteService(int serviceId)
            throws SQLException {

        validateServiceId(serviceId);

        return serviceDAO.deleteService(serviceId);
    }

    // Validate the selected service ID
    private void validateServiceId(int serviceId) {

        if (serviceId <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid service.");
        }
    }

    // Validate all service information
    private Service validateService(int serviceId,
                                    String name,
                                    String price,
                                    String capacity) {

        // Validate service name
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Service name is required.");
        }

        name = name.strip();

        if (name.codePointCount(0, name.length())
                > MAX_NAME_LENGTH) {

            throw new IllegalArgumentException(
                    "Service name must not exceed "
                    + "100 characters.");
        }

        // Validate price
        BigDecimal pricePerKg =
                parseDecimal(price, "Price per kg");

        if (pricePerKg.signum() < 0) {
            throw new IllegalArgumentException(
                    "Price per kg cannot be negative.");
        }

        if (pricePerKg.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException(
                    "Price per kg must not exceed "
                    + "99,999,999.99.");
        }

        // Validate capacity
        BigDecimal maxKgPerLoad =
                parseDecimal(capacity, "Max kg per load");

        if (maxKgPerLoad.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Max kg per load must be greater "
                    + "than zero.");
        }

        if (maxKgPerLoad.compareTo(MAX_CAPACITY) > 0) {
            throw new IllegalArgumentException(
                    "Max kg per load must not exceed "
                    + "999.99.");
        }

        return new Service(
                serviceId,
                name,
                pricePerKg,
                maxKgPerLoad
        );
    }

    // Convert text into an exact decimal value
    private BigDecimal parseDecimal(String value,
                                    String fieldName) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required.");
        }

        value = value.strip();

        if (!value.matches(
                "[+-]?(\\d+(\\.\\d*)?|\\.\\d+)")) {

            throw new IllegalArgumentException(
                    fieldName + " must be a valid number.");
        }

        try {

            BigDecimal decimal = new BigDecimal(value);

            return decimal.setScale(
                    2, RoundingMode.UNNECESSARY);

        } catch (NumberFormatException ex) {

            throw new IllegalArgumentException(
                    fieldName + " must be a valid number.");

        } catch (ArithmeticException ex) {

            throw new IllegalArgumentException(
                    fieldName + " must not contain "
                    + "more than two significant "
                    + "decimal places.");
        }
    }
}
