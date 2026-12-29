package com.astronity.pos.auth.dto;

import java.time.LocalDateTime;

/** a row of the Activity log */
public record AuditLogResponse(
        Long id,
        LocalDateTime at,
        Long actorId,
        /** null when the user is unknown, e.g. a sign-in with a wrong username */
        String actor,
        String action,
        String targetType,
        /** e.g. ORD-0012, Pad Thai, nok */
        String target,
        boolean success,
        String ip,
        String userAgent,
        String detail
) {}
