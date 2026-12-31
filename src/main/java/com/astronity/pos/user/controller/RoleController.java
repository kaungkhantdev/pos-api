package com.astronity.pos.user.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.user.dto.PermissionResponse;
import com.astronity.pos.user.dto.RoleRequest;
import com.astronity.pos.user.dto.RoleResponse;
import com.astronity.pos.user.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Roles tab: what each role may do. Roles are shared by every store; storeId only counts the staff. */
@RestController
@RequestMapping(path = "/api/{version}", version = "v1")
@RequiredArgsConstructor
public class RoleController {
    private final StaffService staffService;

    @GetMapping("permissions")
    @PreAuthorize("@permissions.hasAnywhere('staff')")
    public ApiResponse<List<PermissionResponse>> getPermissions()
    {
        return ApiResponse.ok(staffService.getPermissions());
    }

    @GetMapping("roles")
    @PreAuthorize("@permissions.has(#storeId, 'staff')")
    public ApiResponse<List<RoleResponse>> getRoles(@RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.getRoles(storeId));
    }

    @PostMapping("roles")
    @PreAuthorize("@permissions.isAdmin(#storeId)")
    public ApiResponse<RoleResponse> createRole(@RequestParam Long storeId, @Valid @RequestBody RoleRequest request)
    {
        return ApiResponse.ok(staffService.createRole(storeId, request));
    }

    @PutMapping("roles/{id}")
    @PreAuthorize("@staffAccess.canEditRole(#id, #storeId)")
    public ApiResponse<RoleResponse> updateRole(
            @PathVariable Long id,
            @RequestParam Long storeId,
            @Valid @RequestBody RoleRequest request
    )
    {
        return ApiResponse.ok(staffService.updateRole(id, storeId, request));
    }

    @DeleteMapping("roles/{id}")
    @PreAuthorize("@permissions.isAdmin()")
    public ApiResponse<Void> deleteRole(@PathVariable Long id)
    {
        staffService.deleteRole(id);
        return ApiResponse.ok();
    }
}
