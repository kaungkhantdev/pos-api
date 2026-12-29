package com.astronity.pos.common.security;

import com.astronity.pos.user.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Checks the signed-in user's permissions at a store (permissions.name, seeded in V3):
 * pos, kitchen, discount, void, menu, reports.
 */
@Component
@RequiredArgsConstructor
public class Permissions {
    public static final String VOID = "void";
    public static final String DISCOUNT = "discount";

    private final UserRoleRepository userRoleRepository;
    private final CurrentUser currentUser;

    public boolean has(Long storeId, String permission) {
        return userRoleRepository.findPermissionNames(currentUser.id(), storeId).contains(permission);
    }

    public void require(Long storeId, String permission) {
        if (!has(storeId, permission)) {
            throw new MissingPermissionException(permission);
        }
    }
}
