package com.astronity.pos.upload.service.impl;

import com.astronity.pos.common.storage.ImageStorage;
import com.astronity.pos.upload.dto.UploadRequest;
import com.astronity.pos.upload.dto.UploadResponse;
import com.astronity.pos.upload.exception.NotAllowFolderException;
import com.astronity.pos.upload.service.UploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import static com.astronity.pos.common.constant.AppConstants.ALLOWED_FORDER;

@Service
@RequiredArgsConstructor
public class UploadServiceImpl implements UploadService {
    private final ImageStorage imageStorage;

    @Override
    public UploadResponse uploadImage(UploadRequest request) {
        if (!allowFolder(request.folder())) throw new NotAllowFolderException();
        return new UploadResponse(imageStorage.store(request.folder(), request.file()));
    }

    private boolean allowFolder(String folder)
    {
        return folder != null && !folder.isEmpty() && ALLOWED_FORDER.contains(folder);
    }
}
