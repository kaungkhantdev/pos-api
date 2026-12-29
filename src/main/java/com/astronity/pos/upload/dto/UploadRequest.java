package com.astronity.pos.upload.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

public record UploadRequest(
        @NotBlank(message = "Folder is required.")
        String folder,

        @NotNull(message = "File is required.")
        MultipartFile file
) {}
