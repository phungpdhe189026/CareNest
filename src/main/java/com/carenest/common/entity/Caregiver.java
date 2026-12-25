package com.carenest.common.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity mapped to table {@code Caregivers} (1-to-1 with {@code Users}).
 */
public class Caregiver implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final String CONTRACT_LABOR = "LABOR_CONTRACT";
    public static final String CONTRACT_COLLABORATOR = "COLLABORATOR_CONTRACT";

    public static boolean isLaborContract(String contractType) {
        return CONTRACT_LABOR.equalsIgnoreCase(contractType);
    }

    private int caregiverId;
    private String gender;
    private Integer age;
    private String bio;
    private int experienceYears;
    private String licenseNumber;
    private String licenseFileUrl;
    private LocalDate licenseExpiryDate;
    private String contractType;
    private String baseAddress;
    private double baseLat;
    private double baseLng;
    /** Maps to column {@code is_available}. */
    private boolean available;
    /** Maps to column {@code is_online}. */
    private boolean online;
    private Double currentLat;
    private Double currentLng;
    private LocalDateTime locationUpdatedAt;
    private BigDecimal ratingAvg;
    private int totalReviews;

    public Caregiver() {
    }

    public int getCaregiverId() {
        return caregiverId;
    }

    public void setCaregiverId(int caregiverId) {
        this.caregiverId = caregiverId;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getLicenseFileUrl() {
        return licenseFileUrl;
    }

    public void setLicenseFileUrl(String licenseFileUrl) {
        this.licenseFileUrl = licenseFileUrl;
    }

    public LocalDate getLicenseExpiryDate() {
        return licenseExpiryDate;
    }

    public void setLicenseExpiryDate(LocalDate licenseExpiryDate) {
        this.licenseExpiryDate = licenseExpiryDate;
    }

    public String getContractType() {
        return contractType;
    }

    public void setContractType(String contractType) {
        this.contractType = contractType;
    }

    public String getBaseAddress() {
        return baseAddress;
    }

    public void setBaseAddress(String baseAddress) {
        this.baseAddress = baseAddress;
    }

    public double getBaseLat() {
        return baseLat;
    }

    public void setBaseLat(double baseLat) {
        this.baseLat = baseLat;
    }

    public double getBaseLng() {
        return baseLng;
    }

    public void setBaseLng(double baseLng) {
        this.baseLng = baseLng;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public Double getCurrentLat() {
        return currentLat;
    }

    public void setCurrentLat(Double currentLat) {
        this.currentLat = currentLat;
    }

    public Double getCurrentLng() {
        return currentLng;
    }

    public void setCurrentLng(Double currentLng) {
        this.currentLng = currentLng;
    }

    public LocalDateTime getLocationUpdatedAt() {
        return locationUpdatedAt;
    }

    public void setLocationUpdatedAt(LocalDateTime locationUpdatedAt) {
        this.locationUpdatedAt = locationUpdatedAt;
    }

    public BigDecimal getRatingAvg() {
        return ratingAvg;
    }

    public void setRatingAvg(BigDecimal ratingAvg) {
        this.ratingAvg = ratingAvg;
    }

    public int getTotalReviews() {
        return totalReviews;
    }

    public void setTotalReviews(int totalReviews) {
        this.totalReviews = totalReviews;
    }
}
