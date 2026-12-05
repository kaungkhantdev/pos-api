package com.astronity.pos.user.repository;

import com.astronity.pos.user.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PermissionRepository extends JpaRepository<Permission, Long> {
    List<Permission> findAllByOrderByIdAsc();

    List<Permission> findByNameIn(Collection<String> names);
}
