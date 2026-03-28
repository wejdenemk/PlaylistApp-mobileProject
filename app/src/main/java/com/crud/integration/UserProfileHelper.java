package com.crud.integration;

import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public final class UserProfileHelper {

    public interface RoleCallback {
        void onRole(@NonNull String role);
    }

    private UserProfileHelper() {}

    public static void writeNewUserProfile(@NonNull String uid, @NonNull String email) {
        DatabaseReference ref = FirebaseDbHelper.getInstance().getReference("users").child(uid);
        Map<String, Object> profile = new HashMap<>();
        profile.put("role", UserRoles.ROLE_USER);
        profile.put("email", email);
        ref.setValue(profile);
    }

    /** Creates a default user profile if missing (e.g. accounts created before roles existed). */
    public static void ensureUserProfileIfMissing() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }
        DatabaseReference ref = FirebaseDbHelper.getInstance().getReference("users").child(user.getUid());
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    String email = user.getEmail() != null ? user.getEmail() : "";
                    writeNewUserProfile(user.getUid(), email);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    public static void fetchRoleForCurrentUser(@NonNull RoleCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            callback.onRole(UserRoles.ROLE_USER);
            return;
        }
        FirebaseDbHelper.getInstance().getReference("users").child(user.getUid()).child("role")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String raw = snapshot.getValue(String.class);
                        callback.onRole(UserRoles.normalize(raw));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onRole(UserRoles.ROLE_USER);
                    }
                });
    }

    /**
     * Runs {@code onAllowed} only if the current user is not an admin (regular users);
     * otherwise shows a message and finishes the activity.
     */
    public static void runIfRegularUser(@NonNull AppCompatActivity activity, @NonNull Runnable onAllowed) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(activity, "This section is for regular users only.", Toast.LENGTH_SHORT).show();
            activity.finish();
            return;
        }
        FirebaseDbHelper.getInstance().getReference("users").child(user.getUid()).child("role")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String role = UserRoles.normalize(snapshot.getValue(String.class));
                        if (UserRoles.isAdmin(role)) {
                            Toast.makeText(activity, "This section is for regular users only.", Toast.LENGTH_SHORT).show();
                            activity.finish();
                        } else {
                            onAllowed.run();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        onAllowed.run();
                    }
                });
    }

    /**
     * Runs {@code onAllowed} only if the current user is an admin; otherwise shows a message and finishes the activity.
     */
    public static void runIfAdmin(@NonNull AppCompatActivity activity, @NonNull Runnable onAllowed) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(activity, activity.getString(R.string.admin_only), Toast.LENGTH_SHORT).show();
            activity.finish();
            return;
        }
        FirebaseDbHelper.getInstance().getReference("users").child(user.getUid()).child("role")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String role = UserRoles.normalize(snapshot.getValue(String.class));
                        if (UserRoles.isAdmin(role)) {
                            onAllowed.run();
                        } else {
                            Toast.makeText(activity, activity.getString(R.string.admin_only), Toast.LENGTH_SHORT).show();
                            activity.finish();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(activity, activity.getString(R.string.admin_only), Toast.LENGTH_SHORT).show();
                        activity.finish();
                    }
                });
    }
}
