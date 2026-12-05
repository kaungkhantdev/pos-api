package com.astronity.pos.user.repository;

import com.astronity.pos.user.entity.UserRole;
import com.astronity.pos.user.entity.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {
    @Query(
            "SELECT DISTINCT ur.id.storeId FROM UserRole ur WHERE ur.user.username = :username ORDER BY ur.id.storeId"
    )
    List<Long> findStoreIdsByUsername(String username);

    /** permission names the user has at a store, through their roles there */
    @Query("""
        SELECT DISTINCT rp.permission.name FROM RolePermission rp, UserRole ur
        WHERE ur.role = rp.role AND ur.user.id = :userId AND ur.store.id = :storeId
        """)
    List<String> findPermissionNames(@Param("userId") Long userId, @Param("storeId") Long storeId);

    /** everyone with a role at a store */
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "role"})
    List<UserRole> findByStoreId(Long storeId);

    List<UserRole> findByUserIdAndStoreId(Long userId, Long storeId);

    boolean existsByUserId(Long userId);

    long countByRoleIdAndStoreId(Long roleId, Long storeId);

    boolean existsByRoleId(Long roleId);

    /** active people holding a role at a store */
    @Query("""
        SELECT count(ur) FROM UserRole ur
        WHERE ur.role.id = :roleId AND ur.store.id = :storeId
          AND ur.user.status = com.astronity.pos.user.enums.UserStatus.active
        """)
    long countActiveHolders(@Param("roleId") Long roleId, @Param("storeId") Long storeId);

    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM UserRole ur WHERE ur.user.id = :userId AND ur.store.id = :storeId")
    void deleteByUserAndStore(@Param("userId") Long userId, @Param("storeId") Long storeId);
}
