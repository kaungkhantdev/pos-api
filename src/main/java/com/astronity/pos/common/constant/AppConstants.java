package com.astronity.pos.common.constant;

import java.lang.reflect.Array;
import java.time.Duration;
import java.util.Set;

public final class AppConstants {
    protected AppConstants() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static final String[] PUBLIC_URLS = {
            // Swagger & OpenAPI Document Endpoints
            "/v3/api-docs/**",
            "/v3/api-docs.yaml",
            "/swagger-ui/**",
            "/swagger-ui.html",

            // Public Application Endpoints
            "/api/v*/auth/**",
            "/error"
    };

    // Login
    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    public static final Set<String> ALLOWED_FORDER = Set.of("product", "profile");
}
