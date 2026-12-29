package com.astronity.pos.common.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ImageStorage {
    long MAX_BYTES = 2L * 1024 * 1024;
    String store(String folder, MultipartFile file);
}
