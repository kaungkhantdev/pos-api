package com.astronity.pos.upload.service;

import com.astronity.pos.upload.dto.UploadRequest;
import com.astronity.pos.upload.dto.UploadResponse;

public interface UploadService {
    UploadResponse uploadImage(UploadRequest request);
}
