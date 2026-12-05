package com.astronity.pos.user.repository;

import com.astronity.pos.user.entity.RolePermission;
import com.astronity.pos.user.entity.RolePermissionId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {
    @EntityGraph(attributePaths = "permission")
    List<RolePermission> findAll();

    @EntityGraph(attributePaths = "permission")
    List<RolePermission> findByRoleId(Long roleId);
}
