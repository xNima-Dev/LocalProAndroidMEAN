package com.localpro.localproandroid.models;

import com.localpro.localproandroid.utils.OnboardingValidator;

import java.util.Collections;
import java.util.List;

public class ProviderProfile {
    private String serviceCategory;
    private List<String> serviceCategories;
    private String otherServiceType;
    private List<String> serviceAreas;
    private List<ServiceCitySelection> serviceCities;
    private String experience;
    private double hourlyRate;
    private String bio;
    private String verificationStatus;
    private boolean isVerified;
    private boolean isOnline;
    private int experienceYears;

    public String getServiceCategory() {
        return serviceCategory;
    }

    public List<String> getServiceCategories() {
        return serviceCategories != null ? serviceCategories : Collections.emptyList();
    }

    public String getOtherServiceType() {
        return otherServiceType != null ? otherServiceType : "";
    }

    public List<String> getServiceAreas() {
        return serviceAreas != null ? serviceAreas : Collections.emptyList();
    }

    public List<ServiceCitySelection> getServiceCities() {
        return serviceCities != null ? serviceCities : Collections.emptyList();
    }

    public String getDisplayCategory() {
        return OnboardingValidator.formatCategoriesForDisplay(
                serviceCategories, serviceCategory, otherServiceType);
    }

    public String getExperience() {
        return experience;
    }

    public double getHourlyRate() {
        return hourlyRate;
    }

    public String getBio() {
        return bio;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public boolean isVerified() {
        return isVerified;
    }

    public boolean isOnline() {
        return isOnline;
    }

    public int getExperienceYears() {
        return experienceYears;
    }
}
