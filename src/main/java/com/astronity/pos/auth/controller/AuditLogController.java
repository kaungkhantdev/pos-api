package com.astronity.pos.auth.controller;

import com.astronity.pos.auth.dto.AuditLogResponse;
import com.astronity.pos.auth.service.AuditLogService;
import com.astronity.pos.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/audit-logs", version = "v1")
@RequiredArgsConstructor
public class AuditLogController {
    private final AuditLogService auditLogService;

    /** newest first; from / to are days, both included */
    @GetMapping
    @PreAuthorize("@permissions.hasAnywhere('staff')")
    public ApiResponse<List<AuditLogResponse>> search(
            @RequestParam(required = false) Long actorId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @ParameterObject @PageableDefault(size = 50, sort = {"at", "id"}, direction = Sort.Direction.DESC) Pageable pageable
    )
    {
        return ApiResponse.ok(auditLogService.search(actorId, action, success, from, to, pageable));
    }
}
