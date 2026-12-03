package com.group4.laundry.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProcessingOrder {
    private int orderId;
    private String customerName;
    private LocalDateTime orderDate;
    private String status;
    private LocalDateTime readyAt;
    private LocalDateTime claimedAt;
    private Integer freeDaysOfReady;
    private BigDecimal feePerDayIfReady;

    public ProcessingOrder(int orderId, String customerName, LocalDateTime orderDate,
                           String status, LocalDateTime readyAt, LocalDateTime claimedAt,
                           Integer freeDaysOfReady, BigDecimal feePerDayIfReady) {
        this.orderId = orderId;
        this.customerName = customerName;
        this.orderDate = orderDate;
        this.status = status;
        this.readyAt = readyAt;
        this.claimedAt = claimedAt;
        this.freeDaysOfReady = freeDaysOfReady;
        this.feePerDayIfReady = feePerDayIfReady;
    }

    public int getOrderId() { return orderId; }
    public String getCustomerName() { return customerName; }
    public LocalDateTime getOrderDate() { return orderDate; }
    public String getStatus() { return status; }
    public LocalDateTime getReadyAt() { return readyAt; }
    public LocalDateTime getClaimedAt() { return claimedAt; }
    public Integer getFreeDaysOfReady() { return freeDaysOfReady; }
    public BigDecimal getFeePerDayIfReady() { return feePerDayIfReady; }
}
