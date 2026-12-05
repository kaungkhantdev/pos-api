package com.astronity.pos.auth.service;

import com.astronity.pos.auth.dto.AuditLogResponse;
import com.astronity.pos.auth.entity.AuditLog;
import com.astronity.pos.auth.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

/** the Activity log on the Staff screen */
@Service
@RequiredArgsConstructor
public class AuditLogService {
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(Long actorId, String action, Boolean success,
                                         LocalDate from, LocalDate to, Pageable pageable) {
        Specification<AuditLog> spec = (root, query, cb) -> cb.conjunction();
        if (actorId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("actorId").get("id"), actorId));
        }
        if (action != null && !action.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("action"), action));
        }
        if (success != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("success"), success));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("at"), from.atStartOfDay()));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThan(root.get("at"), to.plusDays(1).atStartOfDay()));
        }
        return auditLogRepository.findAll(spec, pageable).map(AuditLogService::toResponse);
    }

    static AuditLogResponse toResponse(AuditLog log) {
        Map<String, Object> meta = log.getMetadata() == null ? Map.of() : log.getMetadata();
        var actor = log.getActorId();
        return new AuditLogResponse(
                log.getId(),
                log.getAt(),
                actor == null ? null : actor.getId(),
                actor == null ? null : actor.getName(),
                log.getAction(),
                log.getTargetType(),
                meta.get("target") == null ? null : String.valueOf(meta.get("target")),
                Boolean.TRUE.equals(log.getSuccess()),
                log.getIp(),
                log.getUserAgent(),
                meta.get("detail") == null ? null : String.valueOf(meta.get("detail"))
        );
    }
}
