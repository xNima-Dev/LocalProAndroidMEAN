package com.localpro.localproandroid;

import android.app.Application;

import com.localpro.localproandroid.api.RetrofitClient;
import com.localpro.localproandroid.utils.SessionManager;

import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        RetrofitClient.init(this);
        SessionManager.resetUnauthorizedGuard();
    }
}
