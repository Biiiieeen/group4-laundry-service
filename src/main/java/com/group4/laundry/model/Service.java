
package com.group4.laundry.model;

import java.math.BigDecimal;

/**
 * Represents a laundry service record.
 * Member - GHAB
 */
public final class Service {

    private final int serviceId;
    private final String serviceName;
    private final BigDecimal pricePerKg;
    private final BigDecimal maxKgPerLoad;

    // Constructor for existing services
    public Service(int serviceId,
                   String serviceName,
                   BigDecimal pricePerKg,
                   BigDecimal maxKgPerLoad) {

        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.pricePerKg = pricePerKg;
        this.maxKgPerLoad = maxKgPerLoad;
    }

    // Constructor for new services
    public Service(String serviceName,
                   BigDecimal pricePerKg,
                   BigDecimal maxKgPerLoad) {

        this(0, serviceName, pricePerKg, maxKgPerLoad);
    }

    public int getServiceId() {
        return serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public BigDecimal getPricePerKg() {
        return pricePerKg;
    }

    public BigDecimal getMaxKgPerLoad() {
        return maxKgPerLoad;
    }

    // Display the service name in selectors
    @Override
    public String toString() {
        return serviceName;
    }
}
