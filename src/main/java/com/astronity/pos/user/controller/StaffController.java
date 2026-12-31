package com.astronity.pos.user.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.common.security.CurrentUser;
import com.astronity.pos.user.dto.*;
import com.astronity.pos.user.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Staff screen: people, their role at this store, and their account (flowchart 12). */
@RestController
@RequestMapping(path = "/api/{version}/users", version = "v1")
@RequiredArgsConstructor
public class StaffController {
    private final StaffService staffService;
    private final CurrentUser currentUser;

    @GetMapping
    @PreAuthorize("@permissions.has(#storeId, 'staff')")
    public ApiResponse<List<StaffUserResponse>> getStaff(@RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.getStaff(storeId));
    }

    /** what the signed-in user may do at a store, e.g. pos, void (permissions.name) */
    @GetMapping("me/permissions")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<String>> myPermissions(@RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.myPermissions(currentUser.id(), storeId));
    }

    @PostMapping
    @PreAuthorize("@staffAccess.canCreate(#request)")
    public ApiResponse<StaffUserResponse> createStaff(@Valid @RequestBody StaffRequest request)
    {
        return ApiResponse.ok(staffService.createStaff(request));
    }

    @PutMapping("{id}")
    @PreAuthorize("@staffAccess.canUpdate(#id, #request)")
    public ApiResponse<StaffUserResponse> updateStaff(@PathVariable Long id, @Valid @RequestBody StaffRequest request)
    {
        return ApiResponse.ok(staffService.updateStaff(id, request));
    }

    @PostMapping("{id}/reset-password")
    @PreAuthorize("@staffAccess.canManageAccount(#id, #storeId)")
    public ApiResponse<StaffUserResponse> resetPassword(
            @PathVariable Long id,
            @RequestParam Long storeId,
            @Valid @RequestBody ResetPasswordRequest request
    )
    {
        return ApiResponse.ok(staffService.resetPassword(id, storeId, request));
    }

    @PostMapping("{id}/unlock")
    @PreAuthorize("@staffAccess.canManageAccount(#id, #storeId)")
    public ApiResponse<StaffUserResponse> unlock(@PathVariable Long id, @RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.unlock(id, storeId));
    }

    @PostMapping("{id}/disable")
    @PreAuthorize("@staffAccess.canManageAccount(#id, #storeId)")
    public ApiResponse<StaffUserResponse> disable(@PathVariable Long id, @RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.disable(id, storeId));
    }

    @PostMapping("{id}/enable")
    @PreAuthorize("@staffAccess.canManageAccount(#id, #storeId)")
    public ApiResponse<StaffUserResponse> enable(@PathVariable Long id, @RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.enable(id, storeId));
    }

    /** takes away their access to this store */
    @DeleteMapping("{id}")
    @PreAuthorize("@staffAccess.canRemove(#id, #storeId)")
    public ApiResponse<Void> removeFromStore(@PathVariable Long id, @RequestParam Long storeId)
    {
        staffService.removeFromStore(id, storeId);
        return ApiResponse.ok();
    }
}
