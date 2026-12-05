package com.astronity.pos.common.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class S3ImageStorage implements ImageStorage {
    private static final Pattern FOLDER = Pattern.compile("[a-z][a-z0-9-]*");
    /** keys are never reused, so a photo can be cached for good */
    private static final String CACHE_CONTROL = "public, max-age=31536000, immutable";
    /** in an image signature: matches any byte, e.g. the size field in a RIFF header */
    private static final int ANY = -1;

    private final S3Client s3;
    private final S3Properties props;

    @Override
    public String store(String folder, MultipartFile file) {
        if (!FOLDER.matcher(folder).matches()) {
            throw new IllegalArgumentException("Invalid image folder: " + folder);
        }

        if (file == null || file.isEmpty()) {
            throw InvalidImageException.empty();
        }

        if (file.getSize() > MAX_BYTES) {
            throw InvalidImageException.tooLarge(MAX_BYTES);
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Couldn't read the uploaded photo", e);
        }
        ImageType type = ImageType.detect(bytes);
        String key = folder + "/" + UUID.randomUUID() + type.extension;

        try {
            s3.putObject(PutObjectRequest.builder()
                            .bucket(props.bucket())
                            .key(key)
                            .contentType(type.contentType)
                            .cacheControl(CACHE_CONTROL)
                            .build(),
                    RequestBody.fromBytes(bytes));
        } catch (SdkException e) {
            log.error("Couldn't upload {} to bucket {}", key, props.bucket(), e);
            throw new ImageStorageUnavailableException();
        }
        return props.publicUrl() + "/" + key;
    }

    enum ImageType {
        PNG(".png", "image/png", 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'),
        JPEG(".jpg", "image/jpeg", 0xFF, 0xD8, 0xFF),
        // RIFF <4-byte size> WEBP: "RIFF" alone also starts WAV and AVI files
        WEBP(".webp", "image/webp", 'R', 'I', 'F', 'F', ANY, ANY, ANY, ANY, 'W', 'E', 'B', 'P');

        final String extension;
        final String contentType;
        private final int[] signature;

        ImageType(String extension, String contentType, int... signature) {
            this.extension = extension;
            this.contentType = contentType;
            this.signature = signature;
        }

        private boolean matches(byte[] data) {
            if (data.length < signature.length) return false;
            for (int i = 0; i < signature.length; i++) {
                if (signature[i] != ANY && (data[i] & 0xFF) != signature[i]) return false;
            }
            return true;
        }

        static ImageType detect(byte[] data) {
            for (ImageType type : values()) {
                if (type.matches(data)) return type;
            }
            throw InvalidImageException.unsupportedType();
        }
    }
}
