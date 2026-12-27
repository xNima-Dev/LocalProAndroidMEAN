package com.localpro.localproandroid.models;

public class ProviderStatsResponse {
    private String status;
    private double earningsToday;
    private int jobsToday;
    private int activeJobs;
    private Double averageRating;
    private int ratedJobsCount;
    private boolean isOnline;

    public String getStatus() {
        return status;
    }

    public double getEarningsToday() {
        return earningsToday;
    }

    public int getJobsToday() {
        return jobsToday;
    }

    public int getActiveJobs() {
        return activeJobs;
    }

    public Double getAverageRating() {
        return averageRating;
    }

    public int getRatedJobsCount() {
        return ratedJobsCount;
    }

    public boolean isOnline() {
        return isOnline;
    }
}
