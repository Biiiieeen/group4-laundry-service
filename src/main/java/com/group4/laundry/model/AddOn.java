package com.group4.laundry.model;

import java.math.BigDecimal;
import java.util.Objects;

public class AddOn {
    private Integer addOnId;
    private String addOnName;
    private String unitLabel;
    private BigDecimal pricePerUnit;
    private boolean active;

    public AddOn() {
    }

    public AddOn(Integer addOnId, String addOnName, String unitLabel, BigDecimal pricePerUnit, boolean active) {
        this.addOnId = addOnId;
        this.addOnName = addOnName;
        this.unitLabel = unitLabel;
        this.pricePerUnit = pricePerUnit;
        this.active = active;
    }

    public Integer getAddOnId() {
        return addOnId;
    }

    public void setAddOnId(Integer addOnId) {
        this.addOnId = addOnId;
    }

    public String getAddOnName() {
        return addOnName;
    }

    public void setAddOnName(String addOnName) {
        this.addOnName = addOnName;
    }

    public String getUnitLabel() {
        return unitLabel;
    }

    public void setUnitLabel(String unitLabel) {
        this.unitLabel = unitLabel;
    }

    public BigDecimal getPricePerUnit() {
        return pricePerUnit;
    }

    public void setPricePerUnit(BigDecimal pricePerUnit) {
        this.pricePerUnit = pricePerUnit;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        String status = active ? "Active" : "Inactive";
        return addOnName + " (" + unitLabel + " - " + status + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AddOn)) return false;
        AddOn addOn = (AddOn) o;
        return Objects.equals(addOnId, addOn.addOnId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(addOnId);
    }
}
