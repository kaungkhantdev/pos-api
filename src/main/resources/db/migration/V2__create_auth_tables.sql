-- User
CREATE TABLE users (
    id                       BIGINT          NOT NULL AUTO_INCREMENT,
    email                    VARCHAR(255)    NOT NULL,
    name                     TEXT            NOT NULL,
    password_hash            TEXT            NOT NULL,
    username                 VARCHAR(255)    NOT NULL,
    status                   ENUM('active', 'disabled')  NOT NULL DEFAULT 'active',
    email_verified_at        DATETIME        NULL,
    failed_login_attempts    INT             NOT NULL DEFAULT 0,
    locked_until             DATETIME        NULL,
    password_changed_at      DATETIME        NULL,
    last_login_at            DATETIME        NULL COMMENT 'NULL until first sign-in',
    created_at               DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at               DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    UNIQUE KEY uk_users_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Role
CREATE TABLE roles (
    id          BIGINT          NOT NULL AUTO_INCREMENT,
    name        VARCHAR(50)     NOT NULL,
    description TEXT            NOT NULL,
    is_system   BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at               DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at               DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    UNIQUE KEY uk_roles_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Permission
CREATE TABLE permissions (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    name            VARCHAR(100)    NOT NULL,
    resource        VARCHAR(50)     NOT NULL,
    description     TEXT            NOT NULL,

    PRIMARY KEY (id),
    UNIQUE KEY uk_permissions_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Role Permissions
CREATE TABLE role_permissions (
    role_id         BIGINT  NOT NULL,
    permission_id   BIGINT  NOT NULL,

    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role         FOREIGN KEY (role_id)       REFERENCES roles (id)       ON DELETE CASCADE,
    CONSTRAINT fk_role_permissions_permission   FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- User Role
CREATE TABLE user_roles (
    user_id    BIGINT   NOT NULL,
    role_id    BIGINT   NOT NULL,
    store_id   BIGINT   NOT NULL,
    granted_id BIGINT   NULL COMMENT 'users.id of who granted the role',
    granted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id, role_id, store_id),
    KEY idx_user_roles_store (store_id),
    CONSTRAINT fk_user_roles_user       FOREIGN KEY (user_id)    REFERENCES users (id)  ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role       FOREIGN KEY (role_id)    REFERENCES roles (id)  ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_store      FOREIGN KEY (store_id)   REFERENCES stores (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_granted_by FOREIGN KEY (granted_id) REFERENCES users (id)  ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Audit Log
CREATE TABLE audit_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actor_id    BIGINT       NULL,
    action      VARCHAR(50)  NOT NULL COMMENT 'login | void | refund | ...',
    target_type VARCHAR(50)  NULL,
    target_id   BIGINT       NULL COMMENT 'logical ref, no FK',
    success     BOOLEAN      NOT NULL DEFAULT TRUE,
    ip          VARCHAR(255) NULL,
    user_agent  TEXT         NULL,
    metadata    JSON         NULL,
    PRIMARY KEY (id),
    KEY idx_audit_logs_at (at),
    KEY idx_audit_logs_target (target_type, target_id),
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
