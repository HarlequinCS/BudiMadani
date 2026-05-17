package com.example.budimadani;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Follows the device light / dark setting (Settings → Display → Dark theme).
 */
public class BudiMadaniApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
}
