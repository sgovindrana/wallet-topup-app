package com.govind.wallet.controller;

public final class ApiHeaders {

    /**
     * Logged in user id. Kept as a simple header for this demo,
     * in production this would come from the JWT / security context.
     */
    public static final String USER_ID = "X-User-Id";

    private ApiHeaders() {
    }
}
