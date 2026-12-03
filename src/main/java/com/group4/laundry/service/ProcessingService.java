package com.group4.laundry.service;

import com.group4.laundry.dao.ProcessingDAO;
import com.group4.laundry.model.ProcessingOrder;
import java.sql.SQLException;
import java.util.List;

public class ProcessingService {

    private final ProcessingDAO dao = new ProcessingDAO();

    public List<ProcessingOrder> searchOrders(String keyword, String statusFilter) throws SQLException {
        return dao.findOrders(keyword, statusFilter);
    }

    public void advanceStage(int orderId, String currentStatus, String nextStatus) throws SQLException {
        if (!isValidIntermediateTransition(currentStatus, nextStatus)) {
            throw new IllegalStateException(
                "Invalid transition: cannot move from " + currentStatus + " to " + nextStatus + "."
            );
        }
        boolean updated = dao.updateStage(orderId, currentStatus, nextStatus);
        if (!updated) {
            throw new IllegalStateException("Order status was already changed. Please refresh.");
        }
    }

    public void markReady(int orderId, String currentStatus) throws SQLException {
        if (!"FOLDING".equals(currentStatus)) {
            throw new IllegalStateException("Order must be in FOLDING stage before marking READY.");
        }
        boolean updated = dao.markReadyWithSnapshot(orderId);
        if (!updated) {
            throw new IllegalStateException("Order is already READY or cannot be marked READY.");
        }
    }

    public void markClaimed(int orderId, String currentStatus) throws SQLException {
        if (!"READY".equals(currentStatus)) {
            throw new IllegalStateException("Only READY orders can be marked as CLAIMED.");
        }
        boolean updated = dao.markClaimed(orderId);
        if (!updated) {
            throw new IllegalStateException("Order has already been claimed.");
        }
    }

    private boolean isValidIntermediateTransition(String current, String next) {
        if (current == null || next == null) return false;
        return ("PENDING".equals(current) && "WASHING".equals(next))
            || ("WASHING".equals(current) && "DRYING".equals(next))
            || ("DRYING".equals(current) && "FOLDING".equals(next));
    }
}
