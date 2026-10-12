package com.astronity.pos.auth.entity;

import io.swagger.v3.core.util.Json;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "audit_logs"
)
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime at;

    private Long actorId;

    private String action;

    private String targetType;

    private Long targetId;

    private Boolean success;

    private String ip;

    private String userAgent;

    private String metadata;
}
