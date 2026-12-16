package com.carenest.common.entity;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Entity mapped to table {@code Services}.
 */
public class Service implements Serializable {

    private static final long serialVersionUID = 1L;

    private int serviceId;
    private String serviceName;
    private String serviceType;
    private String description;
    private BigDecimal basePrice;
    private double durationHours;
    private String targetConditions;
    private int lateCancelFeePct;
    /** Maps to column {@code is_active}. */
    private boolean active;

    public Service() {
    }

    public int getServiceId() {
        return serviceId;
    }

    public void setServiceId(int serviceId) {
        this.serviceId = serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getServiceType() {
        return serviceType;
    }

    public void setServiceType(String serviceType) {
        this.serviceType = serviceType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public double getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(double durationHours) {
        this.durationHours = durationHours;
    }

    public String getTargetConditions() {
        return targetConditions;
    }

    public void setTargetConditions(String targetConditions) {
        this.targetConditions = targetConditions;
    }

    public int getLateCancelFeePct() {
        return lateCancelFeePct;
    }

    public void setLateCancelFeePct(int lateCancelFeePct) {
        this.lateCancelFeePct = lateCancelFeePct;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
