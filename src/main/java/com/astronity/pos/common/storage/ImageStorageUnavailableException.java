package com.astronity.pos.common.storage;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ImageStorageUnavailableException extends BusinessException {
    public ImageStorageUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, "IMAGE_STORAGE_UNAVAILABLE",
                "Photos can't be uploaded right now. Please try again later.");
    }
}
