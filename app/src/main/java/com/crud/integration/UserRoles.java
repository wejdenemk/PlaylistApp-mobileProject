package com.crud.integration;

import android.text.TextUtils;

public final class UserRoles {

    public static final String ROLE_USER = "user";
    public static final String ROLE_ADMIN = "admin";

    private UserRoles() {}

    public static boolean isAdmin(String role) {
        return ROLE_ADMIN.equals(role);
    }

    /** Missing profile or unknown role is treated as regular user. */
    public static String normalize(String roleFromDb) {
        if (TextUtils.isEmpty(roleFromDb)) {
            return ROLE_USER;
        }
        if (ROLE_ADMIN.equals(roleFromDb)) {
            return ROLE_ADMIN;
        }
        return ROLE_USER;
    }
}
