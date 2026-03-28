package com.crud.integration;

import com.google.firebase.database.FirebaseDatabase;

/**
 * Single Realtime Database entry point. Set FIREBASE_DATABASE_URL if your DB is not in the default region
 * (Firebase Console → Realtime Database → copy URL).
 */
public final class FirebaseDbHelper {

    private static final String FIREBASE_DATABASE_URL = null;

    private static FirebaseDatabase instance;

    public static FirebaseDatabase getInstance() {
        if (instance == null) {
            instance = FIREBASE_DATABASE_URL != null
                    ? FirebaseDatabase.getInstance(FIREBASE_DATABASE_URL)
                    : FirebaseDatabase.getInstance();
        }
        return instance;
    }

    private FirebaseDbHelper() {}
}
