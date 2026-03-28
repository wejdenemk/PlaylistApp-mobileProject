package com.crud.integration;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.UUID;

public final class AlbumCoverStorage {

    private AlbumCoverStorage() {}

    /**
     * Uploads a local image to Firebase Storage and returns its public download URL.
     */
    public static void uploadCover(@NonNull Uri localUri, @NonNull Callback callback) {
        StorageReference ref = FirebaseStorage.getInstance().getReference()
                .child("album_covers")
                .child(UUID.randomUUID().toString() + ".jpg");

        ref.putFile(localUri)
                .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl()
                        .addOnSuccessListener(uri -> callback.onSuccess(uri.toString()))
                        .addOnFailureListener(callback::onFailure))
                .addOnFailureListener(callback::onFailure);
    }

    public interface Callback {
        void onSuccess(String downloadUrl);

        void onFailure(@NonNull Exception e);
    }
}
