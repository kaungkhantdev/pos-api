package com.astronity.pos.user.service;

import com.astronity.pos.user.dto.*;

import java.util.List;

/** the Staff and Roles tabs (flowchart 12) */
public interface StaffService {
    List<StaffUserResponse> getStaff(Long storeId);
    StaffUserResponse createStaff(StaffRequest request);
    StaffUserResponse updateStaff(Long id, StaffRequest request);
    StaffUserResponse resetPassword(Long id, Long storeId, ResetPasswordRequest request);
    StaffUserResponse unlock(Long id, Long storeId);
    StaffUserResponse disable(Long id, Long storeId);
    StaffUserResponse enable(Long id, Long storeId);
    /** takes away their roles at the store; with no store left the account is disabled */
    void removeFromStore(Long id, Long storeId);

    List<PermissionResponse> getPermissions();
    List<RoleResponse> getRoles(Long storeId);
    RoleResponse createRole(Long storeId, RoleRequest request);
    RoleResponse updateRole(Long id, Long storeId, RoleRequest request);
    void deleteRole(Long id);

    /** permission names the signed-in user has at a store */
    List<String> myPermissions(Long userId, Long storeId);
}
