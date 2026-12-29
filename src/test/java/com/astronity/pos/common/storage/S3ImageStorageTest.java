package com.astronity.pos.common.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class S3ImageStorageTest {
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};
    /** also a RIFF file, but audio */
    private static final byte[] WAV = {'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'A', 'V', 'E', 'f', 'm', 't', ' '};

    @Mock
    private S3Client s3;
    private S3ImageStorage storage;

    @BeforeEach
    void setUp() {
        storage = new S3ImageStorage(s3, new S3Properties(
                "http://localhost:9000", "us-east-1", "pos-images", "key", "secret", true,
                "http://localhost:9000/pos-images/"));
    }

    @Test
    void storesUnderRandomKeyWithTypeFromContent() {
        // the name and Content-Type claim JPEG; the bytes are a PNG
        var file = new MockMultipartFile("file", "../../evil.jpg", "image/jpeg", PNG);

        String url = storage.store("products", file);

        var request = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(request.capture(), any(RequestBody.class));
        assertEquals("pos-images", request.getValue().bucket());
        assertTrue(request.getValue().key().matches("products/[0-9a-f-]{36}\\.png"));
        assertEquals("image/png", request.getValue().contentType());
        assertEquals("http://localhost:9000/pos-images/" + request.getValue().key(), url);
    }

    @Test
    void rejectsFilesThatAreNotImages() {
        var file = new MockMultipartFile("file", "photo.png", "image/png", "<script>".getBytes());
        assertThrows(InvalidImageException.class, () -> storage.store("products", file));
        verifyNoInteractions(s3);
    }

    @Test
    void rejectsEmptyAndTooLargeFiles() {
        assertThrows(InvalidImageException.class,
                () -> storage.store("products", new MockMultipartFile("file", new byte[0])));
        byte[] big = new byte[(int) ImageStorage.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        assertThrows(InvalidImageException.class,
                () -> storage.store("products", new MockMultipartFile("file", big)));
        verifyNoInteractions(s3);
    }

    @Test
    void storageDownIsServiceUnavailable() {
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(SdkClientException.create("connection refused"));
        assertThrows(ImageStorageUnavailableException.class,
                () -> storage.store("products", new MockMultipartFile("file", "a.png", "image/png", PNG)));
    }

    @Test
    void storesWebp() {
        storage.store("products", new MockMultipartFile("file", "a.webp", "image/webp", WEBP));

        var request = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(request.capture(), any(RequestBody.class));
        assertTrue(request.getValue().key().matches("products/[0-9a-f-]{36}\\.webp"));
        assertEquals("image/webp", request.getValue().contentType());
    }

    @Test
    void rejectsOtherRiffFiles() {
        var file = new MockMultipartFile("file", "a.webp", "image/webp", WAV);
        assertThrows(InvalidImageException.class, () -> storage.store("products", file));
        verifyNoInteractions(s3);
    }
}
