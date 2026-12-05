package com.astronity.pos.upload.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

import static com.astronity.pos.common.constant.AppConstants.ALLOWED_FORDER;

public class NotAllowFolderException extends BusinessException {
    public NotAllowFolderException() {
        super(
                HttpStatus.FORBIDDEN,
                "NOT_ALLOW",
                "Folder is not allowed. Allowed folders: " + String.join(", ", ALLOWED_FORDER));
    }
}
