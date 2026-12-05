package com.astronity.pos.user.dto;

/** one checkbox on the role editor; resource groups them */
public record PermissionResponse(Long id, String name, String resource, String description) {}
