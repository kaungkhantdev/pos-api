package com.astronity.pos.user.service.impl;

import com.astronity.pos.auth.repository.RefreshTokenRepository;
import com.astronity.pos.common.audit.AuditAction;
import com.astronity.pos.common.audit.AuditLogger;
import com.astronity.pos.common.security.CurrentUser;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.user.dto.*;
import com.astronity.pos.user.entity.*;
import com.astronity.pos.user.enums.UserStatus;
import com.astronity.pos.user.exception.RoleNotFoundException;
import com.astronity.pos.user.exception.StaffException;
import com.astronity.pos.user.exception.UserNotFoundException;
import com.astronity.pos.user.repository.*;
import com.astronity.pos.user.service.StaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StaffServiceImpl implements StaffService {
    /** the built-in role that can do everything (seeded in V3) */
    static final String ADMIN = "Admin";

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final StoreRepository storeRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final AuditLogger auditLogger;
    private final Clock clock;

    // =================== Staff ===================

    @Override
    @Transactional(readOnly = true)
    public List<StaffUserResponse> getStaff(Long storeId) {
        Map<User, List<Long>> roles = new LinkedHashMap<>();
        for (UserRole ur : userRoleRepository.findByStoreId(storeId)) {
            roles.computeIfAbsent(ur.getUser(), u -> new ArrayList<>()).add(ur.getRole().getId());
        }
        return roles.entrySet().stream()
                .sorted(Comparator.comparing(e -> e.getKey().getName(), String.CASE_INSENSITIVE_ORDER))
                .map(e -> toResponse(e.getKey(), e.getValue()))
                .toList();
    }

    @Override
    @Transactional
    public StaffUserResponse createStaff(StaffRequest request) {
        Store store = store(request.storeId());
        if (request.password() == null || request.password().isBlank()) {
            throw StaffException.badRequest("PASSWORD_REQUIRED", "Give the new staff member a temporary password");
        }
        checkUnique(request, null);
        Role role = role(request.roleId());

        User user = userRepository.save(User.builder()
                .name(request.name().trim())
                .username(request.username().trim().toLowerCase())
                .email(request.email().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .status(UserStatus.active)
                .failedLoginAttempts(0)
                .build());
        grant(user, role, store);
        audit(user, "Created " + user.getName() + " (" + user.getUsername() + ") as " + role.getName() + ".");
        return toResponse(user, List.of(role.getId()));
    }

    @Override
    @Transactional
    public StaffUserResponse updateStaff(Long id, StaffRequest request) {
        User user = user(id);
        Store store = store(request.storeId());
        checkUnique(request, id);
        Role role = role(request.roleId());

        List<UserRole> current = userRoleRepository.findByUserIdAndStoreId(id, store.getId());
        boolean wasAdmin = current.stream().anyMatch(ur -> isAdmin(ur.getRole()));
        if (wasAdmin && !isAdmin(role)) {
            requireAnotherAdmin(user, store.getId());
        }

        user.setName(request.name().trim());
        user.setUsername(request.username().trim().toLowerCase());
        user.setEmail(request.email().trim().toLowerCase());

        boolean sameRole = current.size() == 1 && current.getFirst().getRole().getId().equals(role.getId());
        if (!sameRole) {
            userRoleRepository.deleteByUserAndStore(id, store.getId());
            userRoleRepository.flush();
            grant(user, role, store);
            audit(user, user.getName() + " is now " + role.getName() + ".");
        } else {
            audit(user, "Changed the details of " + user.getName() + ".");
        }
        return toResponse(user, List.of(role.getId()));
    }

    @Override
    @Transactional
    public StaffUserResponse resetPassword(Long id, Long storeId, ResetPasswordRequest request) {
        User user = user(id);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPasswordChangedAt(LocalDateTime.now(clock.withZone(java.time.ZoneId.systemDefault())));
        // a new password also lifts a lock
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        audit(user, "Reset the password of " + user.getName() + ".");
        return toResponse(user, roleIds(id, storeId));
    }

    @Override
    @Transactional
    public StaffUserResponse unlock(Long id, Long storeId) {
        User user = user(id);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        audit(user, "Unlocked " + user.getName() + ".");
        return toResponse(user, roleIds(id, storeId));
    }

    @Override
    @Transactional
    public StaffUserResponse disable(Long id, Long storeId) {
        User user = user(id);
        if (id.equals(currentUser.id())) {
            throw StaffException.badRequest("SELF", "You can't disable your own account");
        }
        if (roleIds(id, storeId).stream().anyMatch(r -> isAdmin(role(r)))) {
            requireAnotherAdmin(user, storeId);
        }
        user.setStatus(UserStatus.disabled);
        // signed out everywhere: their refresh tokens stop working
        refreshTokenRepository.revokeAllForUser(id, clock.instant());
        audit(user, "Disabled " + user.getName() + ".");
        return toResponse(user, roleIds(id, storeId));
    }

    @Override
    @Transactional
    public StaffUserResponse enable(Long id, Long storeId) {
        User user = user(id);
        user.setStatus(UserStatus.active);
        audit(user, "Enabled " + user.getName() + ".");
        return toResponse(user, roleIds(id, storeId));
    }

    @Override
    @Transactional
    public void removeFromStore(Long id, Long storeId) {
        User user = user(id);
        if (id.equals(currentUser.id())) {
            throw StaffException.badRequest("SELF", "You can't remove your own account");
        }
        if (roleIds(id, storeId).stream().anyMatch(r -> isAdmin(role(r)))) {
            requireAnotherAdmin(user, storeId);
        }
        userRoleRepository.deleteByUserAndStore(id, storeId);
        userRoleRepository.flush();
        // past orders keep pointing at them, so the account stays; with no store left it can't sign in
        if (!userRoleRepository.existsByUserId(id)) {
            user.setStatus(UserStatus.disabled);
            refreshTokenRepository.revokeAllForUser(id, clock.instant());
        }
        audit(user, "Removed " + user.getName() + " from the store.");
    }

    // =================== Roles ===================

    @Override
    @Transactional(readOnly = true)
    public List<PermissionResponse> getPermissions() {
        return permissionRepository.findAllByOrderByIdAsc().stream()
                .map(p -> new PermissionResponse(p.getId(), p.getName(), p.getResource(), p.getDescription()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponse> getRoles(Long storeId) {
        Map<Long, List<String>> permissionsByRole = permissionsByRole();
        return roleRepository.findAllByOrderByIsSystemDescNameAsc().stream()
                .map(r -> toResponse(r, permissionsByRole.getOrDefault(r.getId(), List.of()), storeId))
                .toList();
    }

    @Override
    @Transactional
    public RoleResponse createRole(Long storeId, RoleRequest request) {
        String name = request.name().trim();
        roleRepository.findByNameIgnoreCase(name).ifPresent(r -> {
            throw StaffException.conflict("ROLE_NAME_TAKEN", "A role named " + name + " already exists");
        });
        Role role = roleRepository.save(Role.builder()
                .name(name)
                .description(blankToEmpty(request.description()))
                .isSystem(false)
                .build());
        setPermissions(role, request.permissions());
        auditRole(role, "Created the role " + name + ".");
        return toResponse(role, sortedNames(request.permissions()), storeId);
    }

    @Override
    @Transactional
    public RoleResponse updateRole(Long id, Long storeId, RoleRequest request) {
        Role role = role(id);
        String name = request.name().trim();
        if (Boolean.TRUE.equals(role.getIsSystem()) && !role.getName().equals(name)) {
            throw StaffException.badRequest("SYSTEM_ROLE", "Built-in roles can't be renamed");
        }
        roleRepository.findByNameIgnoreCase(name).filter(r -> !r.getId().equals(id)).ifPresent(r -> {
            throw StaffException.conflict("ROLE_NAME_TAKEN", "A role named " + name + " already exists");
        });
        role.setName(name);
        role.setDescription(blankToEmpty(request.description()));
        // Admin always keeps every permission, so nobody locks the store out
        List<String> wanted = isAdmin(role)
                ? permissionRepository.findAllByOrderByIdAsc().stream().map(Permission::getName).toList()
                : request.permissions();
        setPermissions(role, wanted);
        auditRole(role, "Changed the role " + name + ".");
        return toResponse(role, sortedNames(wanted), storeId);
    }

    @Override
    @Transactional
    public void deleteRole(Long id) {
        Role role = role(id);
        if (Boolean.TRUE.equals(role.getIsSystem())) {
            throw StaffException.badRequest("SYSTEM_ROLE", "Built-in roles can't be deleted");
        }
        if (userRoleRepository.existsByRoleId(id)) {
            throw StaffException.conflict("ROLE_IN_USE", "Move the people with this role to another role first");
        }
        auditRole(role, "Deleted the role " + role.getName() + ".");
        rolePermissionRepository.deleteAll(rolePermissionRepository.findByRoleId(id));
        roleRepository.delete(role);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> myPermissions(Long userId, Long storeId) {
        return sortedNames(userRoleRepository.findPermissionNames(userId, storeId));
    }

    // =================== Helpers ===================

    /** makes the role's permissions exactly {@code names}: removes the extra rows, adds the missing ones */
    private void setPermissions(Role role, Collection<String> names) {
        Set<String> wanted = new LinkedHashSet<>(names);
        List<Permission> found = permissionRepository.findByNameIn(wanted);
        if (found.size() != wanted.size()) {
            Set<String> known = found.stream().map(Permission::getName).collect(Collectors.toSet());
            wanted.removeAll(known);
            throw StaffException.badRequest("UNKNOWN_PERMISSION", "Unknown permission: " + String.join(", ", wanted));
        }
        Set<String> have = new HashSet<>();
        if (role.getId() != null) {
            for (RolePermission rp : rolePermissionRepository.findByRoleId(role.getId())) {
                if (wanted.contains(rp.getPermission().getName())) {
                    have.add(rp.getPermission().getName());
                } else {
                    rolePermissionRepository.delete(rp);
                }
            }
        }
        for (Permission p : found) {
            if (have.contains(p.getName())) continue;
            RolePermission rp = new RolePermission();
            rp.setRole(role);
            rp.setPermission(p);
            rolePermissionRepository.save(rp);
        }
    }

    private Map<Long, List<String>> permissionsByRole() {
        Map<Long, List<String>> map = new HashMap<>();
        for (RolePermission rp : rolePermissionRepository.findAll()) {
            map.computeIfAbsent(rp.getRole().getId(), k -> new ArrayList<>()).add(rp.getPermission().getName());
        }
        map.replaceAll((k, v) -> sortedNames(v));
        return map;
    }

    private static List<String> sortedNames(Collection<String> names) {
        return names.stream().distinct().sorted().toList();
    }

    private void grant(User user, Role role, Store store) {
        UserRole ur = new UserRole();
        ur.setUser(user);
        ur.setRole(role);
        ur.setStore(store);
        ur.setGrantedId(currentUser.reference());
        userRoleRepository.save(ur);
    }

    /** the store always keeps one active Admin */
    private void requireAnotherAdmin(User user, Long storeId) {
        Role admin = roleRepository.findByNameIgnoreCase(ADMIN).orElse(null);
        if (admin == null) return;
        long active = userRoleRepository.countActiveHolders(admin.getId(), storeId);
        boolean countsSelf = user.getStatus() == UserStatus.active;
        if (active - (countsSelf ? 1 : 0) < 1) {
            throw StaffException.conflict("LAST_ADMIN", user.getName() + " is the only active admin at this store");
        }
    }

    private static boolean isAdmin(Role role) {
        return Boolean.TRUE.equals(role.getIsSystem()) && ADMIN.equalsIgnoreCase(role.getName());
    }

    private void checkUnique(StaffRequest request, Long id) {
        long self = id == null ? -1 : id;
        if (userRepository.existsByUsernameIgnoreCaseAndIdNot(request.username().trim(), self)) {
            throw StaffException.conflict("USERNAME_TAKEN", "The username " + request.username().trim() + " is taken");
        }
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(request.email().trim(), self)) {
            throw StaffException.conflict("EMAIL_TAKEN", "Another account uses " + request.email().trim());
        }
    }

    private List<Long> roleIds(Long userId, Long storeId) {
        return userRoleRepository.findByUserIdAndStoreId(userId, storeId).stream()
                .map(ur -> ur.getRole().getId()).toList();
    }

    private User user(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private Role role(Long id) {
        return roleRepository.findById(id).orElseThrow(() -> new RoleNotFoundException(id));
    }

    private Store store(Long id) {
        return storeRepository.findById(id).orElseThrow(() -> new StoreNotFoundException(id));
    }

    private void audit(User target, String detail) {
        auditLogger.record(currentUser.id(), AuditAction.staff_change, "user", target.getId(), target.getName(), true, detail);
    }

    private void auditRole(Role role, String detail) {
        auditLogger.record(currentUser.id(), AuditAction.staff_change, "role", role.getId(), role.getName(), true, detail);
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private StaffUserResponse toResponse(User u, List<Long> roleIds) {
        return new StaffUserResponse(
                u.getId(),
                u.getName(),
                u.getUsername(),
                u.getEmail(),
                roleIds,
                u.getStatus(),
                u.getLockedUntil(),
                u.getFailedLoginAttempts() == null ? 0 : u.getFailedLoginAttempts(),
                u.getLastLoginAt()
        );
    }

    private RoleResponse toResponse(Role r, List<String> permissions, Long storeId) {
        return new RoleResponse(
                r.getId(),
                r.getName(),
                r.getDescription(),
                Boolean.TRUE.equals(r.getIsSystem()),
                permissions,
                storeId == null ? 0 : userRoleRepository.countByRoleIdAndStoreId(r.getId(), storeId)
        );
    }
}
