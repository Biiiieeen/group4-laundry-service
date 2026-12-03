package com.group4.laundry.service;

import com.group4.laundry.dao.AddOnDao;
import com.group4.laundry.model.AddOn;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

public class AddOnService {
    private final AddOnDao addOnDao;

    public AddOnService() {
        this.addOnDao = new AddOnDao();
    }

    public AddOnService(AddOnDao addOnDao) {
        this.addOnDao = addOnDao;
    }

    public static class ServiceResult<T> {
        private final boolean success;
        private final String message;
        private final T data;

        private ServiceResult(boolean success, String message, T data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }

        public static <T> ServiceResult<T> ok(String message, T data) {
            return new ServiceResult<>(true, message, data);
        }

        public static <T> ServiceResult<T> fail(String message) {
            return new ServiceResult<>(false, message, null);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public T getData() {
            return data;
        }
    }

    public ServiceResult<List<AddOn>> getAllAddOns() {
        try {
            return ServiceResult.ok("Loaded add-ons.", addOnDao.findAll());
        } catch (SQLException e) {
            return ServiceResult.fail("Failed to load add-ons: " + e.getMessage());
        }
    }

    public ServiceResult<List<AddOn>> getActiveAddOnsForOrder() {
        try {
            return ServiceResult.ok("Loaded active add-ons.", addOnDao.findActive());
        } catch (SQLException e) {
            return ServiceResult.fail("Failed to load active add-ons: " + e.getMessage());
        }
    }

    public ServiceResult<List<AddOn>> searchAddOns(String keyword) {
        try {
            if (keyword == null || keyword.trim().isEmpty()) {
                return getAllAddOns();
            }
            return ServiceResult.ok("Search complete.", addOnDao.search(keyword));
        } catch (SQLException e) {
            return ServiceResult.fail("Search failed: " + e.getMessage());
        }
    }

    public ServiceResult<AddOn> createAddOn(String rawName, String rawUnit, String rawPrice, boolean active) {
        BigDecimal parsedPrice;
        try {
            parsedPrice = AddOnValidator.parsePrice(rawPrice);
        } catch (NumberFormatException ex) {
            return ServiceResult.fail("Invalid price per unit. Enter a valid number (e.g., 25.00).");
        }

        String cleanName = AddOnValidator.normalizeText(rawName);
        String cleanUnit = AddOnValidator.normalizeText(rawUnit);
        BigDecimal normalizedPrice;
        try { normalizedPrice = parsedPrice.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException ex) { return ServiceResult.fail("Price must have at most two decimal places."); }

        AddOn candidate = new AddOn(null, cleanName, cleanUnit, normalizedPrice, active);
        List<String> errors = AddOnValidator.validate(candidate);
        if (!errors.isEmpty()) {
            return ServiceResult.fail(String.join("\n", errors));
        }

        try {
            if (addOnDao.existsByName(cleanName, null)) {
                return ServiceResult.fail("An add-on with that name already exists.");
            }
            int id = addOnDao.insert(candidate);
            if (id <= 0) {
                return ServiceResult.fail("Could not save new add-on.");
            }
            candidate.setAddOnId(id);
            return ServiceResult.ok("Add-on created successfully.", candidate);
        } catch (ArithmeticException ex) {
            return ServiceResult.fail("Price per unit can have at most 2 decimal places.");
        } catch (SQLException e) {
            return ServiceResult.fail("Database error while creating add-on: " + e.getMessage());
        }
    }

    public ServiceResult<AddOn> updateAddOn(int addOnId, String rawName, String rawUnit, String rawPrice, boolean active) {
        BigDecimal parsedPrice;
        try {
            parsedPrice = AddOnValidator.parsePrice(rawPrice);
        } catch (NumberFormatException ex) {
            return ServiceResult.fail("Invalid price per unit. Enter a valid number (e.g., 25.00).");
        }

        String cleanName = AddOnValidator.normalizeText(rawName);
        String cleanUnit = AddOnValidator.normalizeText(rawUnit);
        BigDecimal normalizedPrice;
        try { normalizedPrice = parsedPrice.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException ex) { return ServiceResult.fail("Price must have at most two decimal places."); }

        AddOn updated = new AddOn(addOnId, cleanName, cleanUnit, normalizedPrice, active);
        List<String> errors = AddOnValidator.validate(updated);
        if (!errors.isEmpty()) {
            return ServiceResult.fail(String.join("\n", errors));
        }

        try {
            if (addOnDao.existsByName(cleanName, addOnId)) {
                return ServiceResult.fail("Another add-on already uses that name.");
            }
            boolean saved = addOnDao.update(updated);
            if (!saved) {
                return ServiceResult.fail("Add-on record not found.");
            }
            return ServiceResult.ok("Add-on updated successfully.", updated);
        } catch (ArithmeticException ex) {
            return ServiceResult.fail("Price per unit can have at most 2 decimal places.");
        } catch (SQLException e) {
            return ServiceResult.fail("Database error while updating add-on: " + e.getMessage());
        }
    }

    public ServiceResult<Boolean> setActiveStatus(int addOnId, boolean active) {
        try {
            boolean updated = addOnDao.setActive(addOnId, active);
            if (!updated) {
                return ServiceResult.fail("Add-on record not found.");
            }
            return ServiceResult.ok(active ? "Add-on activated." : "Add-on deactivated.", active);
        } catch (SQLException e) {
            return ServiceResult.fail("Database error while updating availability: " + e.getMessage());
        }
    }

    public ServiceResult<Void> deleteAddOnSafely(int addOnId) {
        try {
            if (addOnDao.isReferencedInOrders(addOnId)) {
                return ServiceResult.fail(
                        "Cannot delete this add-on because it is used in existing orders. " +
                        "Set its status to Inactive instead to preserve order history.");
            }
            boolean deleted = addOnDao.deleteIfUnused(addOnId);
            if (!deleted) {
                return ServiceResult.fail("Add-on could not be deleted.");
            }
            return ServiceResult.ok("Add-on deleted successfully.", null);
        } catch (SQLException e) {
            return ServiceResult.fail("Database error while deleting add-on: " + e.getMessage());
        }
    }

    public List<AddOn> safeEmptyList() {
        return Collections.emptyList();
    }
}
