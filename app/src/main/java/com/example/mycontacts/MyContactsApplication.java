package com.example.mycontacts;

import android.app.Application;
import android.util.Log;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.FirebaseDatabase;

public class MyContactsApplication extends Application {
    private static final String TAG = "MyContactsApp";

    @Override
    public void onCreate() {
        super.onCreate();
        
        // Initialize Firebase
        if (FirebaseApp.initializeApp(this) != null) {
            Log.d(TAG, "Firebase initialized successfully");
            
            // Enable offline persistence
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
            
            // Keep data synced even when offline
            FirebaseDatabase.getInstance().getReference("contacts").keepSynced(true);
            
            Log.d(TAG, "Firebase persistence and sync enabled");
        } else {
            Log.e(TAG, "Failed to initialize Firebase");
        }
    }
}
