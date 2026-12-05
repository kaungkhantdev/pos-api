package com.astronity.pos.user.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.common.security.CurrentUser;
import com.astronity.pos.user.dto.*;
import com.astronity.pos.user.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
    public ApiResponse<List<StaffUserResponse>> getStaff(@RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.getStaff(storeId));
    }

    /** what the signed-in user may do at a store: pos, kitchen, discount, void, menu, reports */
    @GetMapping("me/permissions")
    public ApiResponse<List<String>> myPermissions(@RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.myPermissions(currentUser.id(), storeId));
    }

    @PostMapping
    public ApiResponse<StaffUserResponse> createStaff(@Valid @RequestBody StaffRequest request)
    {
        return ApiResponse.ok(staffService.createStaff(request));
    }

    @PutMapping("{id}")
    public ApiResponse<StaffUserResponse> updateStaff(@PathVariable Long id, @Valid @RequestBody StaffRequest request)
    {
        return ApiResponse.ok(staffService.updateStaff(id, request));
    }

    @PostMapping("{id}/reset-password")
    public ApiResponse<StaffUserResponse> resetPassword(
            @PathVariable Long id,
            @RequestParam Long storeId,
            @Valid @RequestBody ResetPasswordRequest request
    )
    {
        return ApiResponse.ok(staffService.resetPassword(id, storeId, request));
    }

    @PostMapping("{id}/unlock")
    public ApiResponse<StaffUserResponse> unlock(@PathVariable Long id, @RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.unlock(id, storeId));
    }

    @PostMapping("{id}/disable")
    public ApiResponse<StaffUserResponse> disable(@PathVariable Long id, @RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.disable(id, storeId));
    }

    @PostMapping("{id}/enable")
    public ApiResponse<StaffUserResponse> enable(@PathVariable Long id, @RequestParam Long storeId)
    {
        return ApiResponse.ok(staffService.enable(id, storeId));
    }

    /** takes away their access to this store */
    @DeleteMapping("{id}")
    public ApiResponse<Void> removeFromStore(@PathVariable Long id, @RequestParam Long storeId)
    {
        staffService.removeFromStore(id, storeId);
        return ApiResponse.ok();
    }
}
