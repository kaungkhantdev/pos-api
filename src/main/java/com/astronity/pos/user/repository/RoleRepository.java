package com.astronity.pos.user.repository;

import com.astronity.pos.user.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    List<Role> findAllByOrderByIsSystemDescNameAsc();

    Optional<Role> findByNameIgnoreCase(String name);
}
