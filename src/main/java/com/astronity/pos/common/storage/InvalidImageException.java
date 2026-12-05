package com.astronity.pos.common.storage;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidImageException extends BusinessException {
    private InvalidImageException(HttpStatus status, String code, String message) {
        super(status, code, message);
    }

    public static InvalidImageException empty() {
        return new InvalidImageException(HttpStatus.BAD_REQUEST, "IMAGE_EMPTY", "Choose a photo to upload");
    }

    public static InvalidImageException tooLarge(long maxBytes) {
        return new InvalidImageException(HttpStatus.CONTENT_TOO_LARGE, "IMAGE_TOO_LARGE",
                "The photo must be " + (maxBytes / (1024 * 1024)) + " MB or smaller");
    }

    public static InvalidImageException unsupportedType() {
        return new InvalidImageException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "IMAGE_TYPE_NOT_SUPPORTED",
                "The photo must be a PNG, JPG or WebP");
    }
}
