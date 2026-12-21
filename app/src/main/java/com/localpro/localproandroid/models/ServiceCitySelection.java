package com.localpro.localproandroid.models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Selected city coverage inside a single Sri Lankan district.
 */
public class ServiceCitySelection {
    private String district;
    private boolean wholeDistrict;
    private List<String> cities;

    public ServiceCitySelection() {
        this.cities = new ArrayList<>();
    }

    public ServiceCitySelection(String district, boolean wholeDistrict, List<String> cities) {
        this.district = district != null ? district.trim() : "";
        this.wholeDistrict = wholeDistrict;
        this.cities = wholeDistrict || cities == null ? new ArrayList<>() : new ArrayList<>(cities);
    }

    public String getDistrict() {
        return district != null ? district : "";
    }

    public boolean isWholeDistrict() {
        return wholeDistrict;
    }

    public List<String> getCities() {
        return cities != null ? cities : Collections.emptyList();
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public void setWholeDistrict(boolean wholeDistrict) {
        this.wholeDistrict = wholeDistrict;
        if (wholeDistrict) {
            this.cities = new ArrayList<>();
        }
    }

    public void setCities(List<String> cities) {
        this.cities = cities != null ? new ArrayList<>(cities) : new ArrayList<>();
    }
}
