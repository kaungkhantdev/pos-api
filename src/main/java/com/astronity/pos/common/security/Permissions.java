package com.astronity.pos.common.security;

import com.astronity.pos.user.repository.UserRoleRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * The rules behind {@code @PreAuthorize} on the controllers (flowchart 12). Roles are held per store, so a
 * permission is always checked at the store that owns the data:
 * <ul>
 *   <li>the request names the store: {@code @permissions.has(#storeId, 'reports')}</li>
 *   <li>only a record id is sent: {@code @permissions.hasFor('order', #id, 'void')}</li>
 *   <li>several rules at once: {@code @permissions.all(rule, rule)}; {@code and} / {@code or} don't work on them</li>
 * </ul>
 * Several permission names mean any one of them is enough. The names are permissions.name (V3, V16).
 */
@Component("permissions")
@RequiredArgsConstructor
public class Permissions {
    public static final String POS = "pos";
    public static final String DISCOUNT = "discount";
    public static final String STAFF = "staff";

    private final UserRoleRepository userRoleRepository;
    private final CurrentUser currentUser;
    private final EntityManager entityManager;

    /** has any of the permissions at the store */
    public PermissionDecision has(Long storeId, String... anyOf) {
        return decide(userRoleRepository.findPermissionNames(currentUser.id(), storeId), anyOf);
    }

    /** has any of the permissions at the store the record belongs to; 404 when there is no such record */
    public PermissionDecision hasFor(StoreRecord record, Long id, String... anyOf) {
        return has(storeOf(record, id), anyOf);
    }

    /** has any of the permissions at some store; only for data that belongs to no store */
    public PermissionDecision hasAnywhere(String... anyOf) {
        return decide(userRoleRepository.findPermissionNamesAtAnyStore(currentUser.id()), anyOf);
    }

    /** has any role at the store: for what every screen needs, like the menu */
    public PermissionDecision memberOf(Long storeId) {
        return userRoleRepository.worksAt(currentUser.id(), storeId)
                ? PermissionDecision.granted()
                : PermissionDecision.denied("You don't work at this store.");
    }

    public PermissionDecision memberFor(StoreRecord record, Long id) {
        return memberOf(storeOf(record, id));
    }

    /** holds the built-in Admin role at the store */
    public PermissionDecision isAdmin(Long storeId) {
        return admin(userRoleRepository.isAdminAt(currentUser.id(), storeId));
    }

    /** holds the built-in Admin role at some store */
    public PermissionDecision isAdmin() {
        return admin(userRoleRepository.isAdminAtAnyStore(currentUser.id()));
    }

    /** every rule must pass; the first one that doesn't is the answer */
    public PermissionDecision all(PermissionDecision... decisions) {
        for (PermissionDecision decision : decisions) {
            if (!decision.isGranted()) {
                return decision;
            }
        }
        return PermissionDecision.granted();
    }

    private Long storeOf(StoreRecord record, Long id) {
        return entityManager.createQuery(record.storeIdQuery, Long.class)
                .setParameter("id", id)
                .getResultStream().findFirst()
                .orElseThrow(() -> record.notFound.apply(id));
    }

    private static PermissionDecision decide(Collection<String> held, String... anyOf) {
        List<String> wanted = List.of(anyOf);
        return PermissionDecision.needs(wanted.stream().anyMatch(held::contains), wanted);
    }

    private static PermissionDecision admin(boolean granted) {
        return granted ? PermissionDecision.granted()
                : PermissionDecision.denied("Only an Admin can do this.");
    }
}
