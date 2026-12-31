package com.astronity.pos.common.security;

import org.springframework.security.authorization.AuthorizationDecision;

import java.util.List;

/** The answer of a @PreAuthorize rule; when it's no, {@link #getReason()} tells the user why (403 MISSING_PERMISSION). */
public class PermissionDecision extends AuthorizationDecision {
    private static final PermissionDecision GRANTED = new PermissionDecision(true, null);

    private final String reason;

    private PermissionDecision(boolean granted, String reason) {
        super(granted);
        this.reason = reason;
    }

    public static PermissionDecision granted() {
        return GRANTED;
    }

    public static PermissionDecision denied(String reason) {
        return new PermissionDecision(false, reason);
    }

    /** granted, or a denial that names what is missing */
    static PermissionDecision needs(boolean granted, List<String> anyOf) {
        return granted ? GRANTED : denied(
                "You need the \"" + String.join("\" or \"", anyOf) + "\" permission. Ask a manager to do this.");
    }

    public String getReason() {
        return reason;
    }
}
