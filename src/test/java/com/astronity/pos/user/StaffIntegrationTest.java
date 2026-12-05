package com.astronity.pos.user;

import com.astronity.pos.auth.service.AuditLogService;
import com.astronity.pos.common.security.MissingPermissionException;
import com.astronity.pos.common.security.Permissions;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.repository.StoreRepository;
import com.astronity.pos.user.dto.*;
import com.astronity.pos.user.entity.User;
import com.astronity.pos.user.enums.UserStatus;
import com.astronity.pos.user.exception.StaffException;
import com.astronity.pos.user.repository.RoleRepository;
import com.astronity.pos.user.repository.UserRepository;
import com.astronity.pos.user.service.StaffService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Staff, roles, permissions and the Activity log against the real database (flowchart 12); rolled back. */
@SpringBootTest
@Transactional
class StaffIntegrationTest {
    @Autowired StaffService staffService;
    @Autowired AuditLogService auditLogService;
    @Autowired Permissions permissions;
    @Autowired StoreRepository storeRepository;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired EntityManager em;

    Store store;
    User admin;
    Long adminRoleId;
    String tag;

    @BeforeEach
    void setUp() {
        admin = userRepository.findByUsername("admin").orElseThrow();
        signInAs(admin);
        store = storeRepository.findAll().getFirst();
        adminRoleId = roleRepository.findByNameIgnoreCase("Admin").orElseThrow().getId();
        tag = String.valueOf(System.nanoTime() % 1_000_000);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void signInAs(User user) {
        var jwt = Jwt.withTokenValue("t").header("alg", "none").subject(user.getUsername()).claim("userId", user.getId()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    private RoleResponse cashierRole() {
        return staffService.createRole(store.getId(), new RoleRequest("Test Cashier " + tag, "Counter", List.of("pos", "discount")));
    }

    private StaffUserResponse newStaff(Long roleId) {
        return staffService.createStaff(new StaffRequest(store.getId(), "Nok " + tag, "nok" + tag,
                "nok" + tag + "@test.local", roleId, "Temp1234"));
    }

    @Test
    void createsStaffWithAHashedPasswordAndListsThem() {
        RoleResponse cashier = cashierRole();
        StaffUserResponse nok = newStaff(cashier.id());
        em.flush();

        assertEquals(List.of(cashier.id()), nok.roleIds());
        User saved = userRepository.findById(nok.id()).orElseThrow();
        assertTrue(passwordEncoder.matches("Temp1234", saved.getPasswordHash()));
        assertTrue(staffService.getStaff(store.getId()).stream().anyMatch(u -> u.id().equals(nok.id())));
        assertEquals(1, staffService.getRoles(store.getId()).stream()
                .filter(r -> r.id().equals(cashier.id())).findFirst().orElseThrow().staffCount());

        assertThrows(StaffException.class, () -> staffService.createStaff(new StaffRequest(store.getId(), "Other",
                "nok" + tag, "other" + tag + "@test.local", cashier.id(), "Temp1234")));
    }

    @Test
    void theLastAdminCantBeDemotedDisabledOrRemoved_andNobodyDisablesThemselves() {
        StaffException demote = assertThrows(StaffException.class, () -> staffService.updateStaff(admin.getId(),
                new StaffRequest(store.getId(), admin.getName(), admin.getUsername(), admin.getEmail(), cashierRole().id(), null)));
        assertEquals("LAST_ADMIN", demote.getCode());
        assertEquals("SELF", assertThrows(StaffException.class,
                () -> staffService.disable(admin.getId(), store.getId())).getCode());

        // with a second admin, the other one can be disabled
        StaffUserResponse second = newStaff(adminRoleId);
        StaffUserResponse disabled = staffService.disable(second.id(), store.getId());
        assertEquals(UserStatus.disabled, disabled.status());
    }

    @Test
    void unlockAndResetPasswordClearTheLock() {
        StaffUserResponse nok = newStaff(cashierRole().id());
        User u = userRepository.findById(nok.id()).orElseThrow();
        u.setFailedLoginAttempts(5);
        u.setLockedUntil(java.time.LocalDateTime.now().plusMinutes(10));

        assertNull(staffService.unlock(nok.id(), store.getId()).lockedUntil());
        u.setFailedLoginAttempts(5);
        StaffUserResponse reset = staffService.resetPassword(nok.id(), store.getId(), new ResetPasswordRequest("NewPass99"));
        assertEquals(0, reset.failedAttempts());
        assertTrue(passwordEncoder.matches("NewPass99", userRepository.findById(nok.id()).orElseThrow().getPasswordHash()));
    }

    @Test
    void removingFromTheOnlyStoreDisablesTheAccount() {
        StaffUserResponse nok = newStaff(cashierRole().id());
        staffService.removeFromStore(nok.id(), store.getId());
        em.flush();
        assertEquals(UserStatus.disabled, userRepository.findById(nok.id()).orElseThrow().getStatus());
        assertTrue(staffService.getStaff(store.getId()).stream().noneMatch(s -> s.id().equals(nok.id())));
    }

    @Test
    void roles_keepTheirPermissions_builtInOnesAreProtected_andInUseOnesStay() {
        RoleResponse cashier = cashierRole();
        assertEquals(List.of("discount", "pos"), cashier.permissions());

        RoleResponse changed = staffService.updateRole(cashier.id(), store.getId(),
                new RoleRequest(cashier.name(), "Counter + voids", List.of("pos", "void")));
        assertEquals(List.of("pos", "void"), changed.permissions());

        assertEquals("UNKNOWN_PERMISSION", assertThrows(StaffException.class, () -> staffService.updateRole(cashier.id(),
                store.getId(), new RoleRequest(cashier.name(), "", List.of("fly")))).getCode());
        assertEquals("SYSTEM_ROLE", assertThrows(StaffException.class, () -> staffService.deleteRole(adminRoleId)).getCode());

        // Admin always keeps every permission
        RoleResponse admin = staffService.updateRole(adminRoleId, store.getId(), new RoleRequest("Admin", "All", List.of()));
        assertEquals(staffService.getPermissions().size(), admin.permissions().size());

        newStaff(cashier.id());
        em.flush();
        assertEquals("ROLE_IN_USE", assertThrows(StaffException.class, () -> staffService.deleteRole(cashier.id())).getCode());
    }

    @Test
    void permissionsComeFromTheRolesAtTheStore() {
        StaffUserResponse nok = newStaff(cashierRole().id());
        em.flush();

        assertEquals(List.of("discount", "pos"), staffService.myPermissions(nok.id(), store.getId()));
        signInAs(userRepository.findById(nok.id()).orElseThrow());
        assertTrue(permissions.has(store.getId(), "discount"));
        assertThrows(MissingPermissionException.class, () -> permissions.require(store.getId(), Permissions.VOID));
    }

    @Test
    void staffChangesAreInTheActivityLog() {
        StaffUserResponse nok = newStaff(cashierRole().id());
        staffService.unlock(nok.id(), store.getId());
        em.flush();

        var page = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "at", "id"));
        var logs = auditLogService.search(admin.getId(), "staff_change", true, null, null, page).getContent();
        assertTrue(logs.stream().anyMatch(l -> ("Unlocked Nok " + tag + ".").equals(l.detail())));
        assertTrue(logs.stream().allMatch(l -> admin.getName().equals(l.actor())));
    }
}
