package com.astronity.pos.common.audit;

import com.astronity.pos.auth.entity.AuditLog;
import com.astronity.pos.auth.repository.AuditLogRepository;
import com.astronity.pos.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Writes audit_logs (flowchart 12 · Audit): who, what, the target record, IP and device.
 * An entry joins the caller's transaction, so a change that rolls back leaves no log behind.
 * Sign-in isn't transactional, so its entries (failed ones too) are saved on their own.
 */
@Component
@RequiredArgsConstructor
public class AuditLogger {
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    /**
     * @param actorId    who did it; null when unknown (e.g. a sign-in with a wrong username)
     * @param targetType order, product, ingredient, user, role
     * @param target     what the Activity log shows for the target, e.g. ORD-0012
     * @param detail     what happened, in words
     */
    @Transactional
    public void record(Long actorId, AuditAction action, String targetType, Long targetId, String target,
                       boolean success, String detail) {
        AuditLog log = new AuditLog();
        log.setActorId(actorId == null ? null : userRepository.getReferenceById(actorId));
        log.setAction(action.name());
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setSuccess(success);
        Map<String, Object> metadata = new LinkedHashMap<>();
        if (target != null) metadata.put("target", target);
        if (detail != null) metadata.put("detail", detail);
        log.setMetadata(metadata);

        HttpServletRequest request = currentRequest();
        if (request != null) {
            String forwarded = request.getHeader("X-Forwarded-For");
            log.setIp(forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : request.getRemoteAddr());
            log.setUserAgent(request.getHeader("User-Agent"));
        }
        auditLogRepository.save(log);
    }

    private static HttpServletRequest currentRequest() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs
                ? attrs.getRequest() : null;
    }
}
