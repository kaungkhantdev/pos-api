package com.astronity.pos.user.security;

import com.astronity.pos.common.security.CurrentUser;
import com.astronity.pos.common.security.PermissionDecision;
import com.astronity.pos.common.security.Permissions;
import com.astronity.pos.user.dto.StaffRequest;
import com.astronity.pos.user.entity.Role;
import com.astronity.pos.user.exception.RoleNotFoundException;
import com.astronity.pos.user.exception.UserNotFoundException;
import com.astronity.pos.user.repository.RolePermissionRepository;
import com.astronity.pos.user.repository.RoleRepository;
import com.astronity.pos.user.repository.UserRepository;
import com.astronity.pos.user.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * Who may change which staff account, used by {@code @PreAuthorize} on StaffController and RoleController.
 * On top of the staff permission, nobody can give out or take over more access than they have themselves.
 */
@Component("staffAccess")
@RequiredArgsConstructor
public class StaffAccess {
    private final Permissions permissions;
    private final CurrentUser currentUser;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public PermissionDecision canCreate(StaffRequest request) {
        PermissionDecision staff = permissions.has(request.storeId(), Permissions.STAFF);
        return staff.isGranted() ? canGive(request.roleId(), request.storeId()) : staff;
    }

    /** the person may be new to this store, so they don't have to work there yet */
    public PermissionDecision canUpdate(Long userId, StaffRequest request) {
        PermissionDecision staff = permissions.has(request.storeId(), Permissions.STAFF);
        if (!staff.isGranted()) {
            return staff;
        }
        requireUser(userRepository.existsById(userId), userId);
        PermissionDecision account = canManageEverywhere(userId);
        return account.isGranted() ? canGive(request.roleId(), request.storeId()) : account;
    }

    /** password, lock and status work at every store, so every store the person works at counts */
    public PermissionDecision canManageAccount(Long userId, Long storeId) {
        PermissionDecision staff = permissions.has(storeId, Permissions.STAFF);
        if (!staff.isGranted()) {
            return staff;
        }
        requireUser(userRoleRepository.existsByUserIdAndStoreId(userId, storeId), userId);
        return canManageEverywhere(userId);
    }

    /** only takes away the access to this store */
    public PermissionDecision canRemove(Long userId, Long storeId) {
        PermissionDecision staff = permissions.has(storeId, Permissions.STAFF);
        if (!staff.isGranted()) {
            return staff;
        }
        requireUser(userRoleRepository.existsByUserIdAndStoreId(userId, storeId), userId);
        return canManageAt(userId, storeId);
    }

    /** a role is shared by every store, so changing it takes an Admin of each store that uses it */
    public PermissionDecision canEditRole(Long roleId, Long storeId) {
        PermissionDecision admin = permissions.isAdmin(storeId);
        if (!admin.isGranted()) {
            return admin;
        }
        boolean everywhere = userRoleRepository.findStoreIdsByRoleId(roleId).stream()
                .allMatch(id -> userRoleRepository.isAdminAt(currentUser.id(), id));
        return everywhere ? admin : PermissionDecision.denied(
                "Another store uses this role too. Only someone who is Admin at every store that uses it can change it.");
    }

    private PermissionDecision canManageEverywhere(Long userId) {
        for (Long storeId : userRoleRepository.findStoreIdsByUserId(userId)) {
            PermissionDecision decision = canManageAt(userId, storeId);
            if (!decision.isGranted()) {
                return decision;
            }
        }
        return PermissionDecision.granted();
    }

    private PermissionDecision canManageAt(Long userId, Long storeId) {
        boolean allowed = covers(storeId,
                userRoleRepository.findAssignedPermissionNames(userId, storeId),
                userRoleRepository.holdsAdminRoleAt(userId, storeId))
                && permissions.has(storeId, Permissions.STAFF).isGranted();
        return allowed ? PermissionDecision.granted()
                : PermissionDecision.denied("This person has access that you don't have. Ask an Admin to do this.");
    }

    private PermissionDecision canGive(Long roleId, Long storeId) {
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new RoleNotFoundException(roleId));
        List<String> names = rolePermissionRepository.findByRoleId(roleId).stream()
                .map(rp -> rp.getPermission().getName()).toList();
        return covers(storeId, names, role.isAdmin()) ? PermissionDecision.granted()
                : PermissionDecision.denied("The " + role.getName() + " role has access that you don't have. Ask an Admin to do this.");
    }

    /** the signed-in user has at least this access at the store */
    private boolean covers(Long storeId, Collection<String> names, boolean admin) {
        Long me = currentUser.id();
        return userRoleRepository.isAdminAt(me, storeId)
                || !admin && userRoleRepository.findPermissionNames(me, storeId).containsAll(names);
    }

    private static void requireUser(boolean exists, Long userId) {
        if (!exists) {
            throw new UserNotFoundException(userId);
        }
    }
}
