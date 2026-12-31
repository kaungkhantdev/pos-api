package com.astronity.pos.upload.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.upload.dto.UploadRequest;
import com.astronity.pos.upload.dto.UploadResponse;
import com.astronity.pos.upload.service.UploadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/upload", version = "v1")
@RequiredArgsConstructor
public class UploadController {
    private final UploadService uploadService;

    @PostMapping(path = "image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@permissions.hasAnywhere('menu', 'settings')")
    public ApiResponse<UploadResponse> uploadImage(@Valid @ModelAttribute UploadRequest request)
    {
        return ApiResponse.ok(uploadService.uploadImage(request));
    }
}
