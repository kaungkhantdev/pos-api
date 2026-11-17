package com.astronity.pos.user.repository;

import com.astronity.pos.user.entity.UserRole;
import com.astronity.pos.user.entity.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {
    @Query(
            "SELECT DISTINCT ur.id.storeId FROM UserRole ur WHERE ur.user.username = :username ORDER BY ur.id.storeId"
    )
    List<Long> findStoreIdsByUsername(String username);
}
