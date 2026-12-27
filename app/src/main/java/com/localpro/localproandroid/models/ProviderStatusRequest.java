package com.localpro.localproandroid.models;

public class ProviderStatusRequest {
    private final boolean isOnline;

    public ProviderStatusRequest(boolean isOnline) {
        this.isOnline = isOnline;
    }

    public boolean isOnline() {
        return isOnline;
    }
}
