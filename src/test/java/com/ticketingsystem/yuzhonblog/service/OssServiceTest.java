package com.ticketingsystem.yuzhonblog.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.ObjectMetadata;
import com.ticketingsystem.yuzhonblog.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OssServiceTest {
    @Mock private OssConfigService config;
    @Mock private OSS client;
    private OssService service;

    @BeforeEach
    void setUp() { service = new OssService(config); }

    @Test
    void uploadFile_ValidWebP_IsStored() throws Exception {
        assertAccepted(new MockMultipartFile("file", "image.webp", "image/webp", webp()));
    }

    @Test
    void uploadFile_WebPWithPartialStreamReads_IsStored() throws Exception {
        byte[] content = webp();
        assertAccepted(new MockMultipartFile("file", "image.webp", "image/webp", content) {
            @Override public InputStream getInputStream() {
                return new FilterInputStream(new ByteArrayInputStream(content)) {
                    @Override public int read(byte[] b, int off, int len) throws IOException {
                        return super.read(b, off, Math.min(len, 3));
                    }
                };
            }
        });
    }

    @Test
    void uploadFile_Png_RemainsSupported() throws Exception {
        byte[] png = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jD1sAAAAASUVORK5CYII=");
        assertAccepted(new MockMultipartFile("file", "image.png", "image/png", png));
    }

    @ParameterizedTest
    @MethodSource("invalidWebpHeaders")
    void uploadFile_SpoofedOrTruncatedWebP_IsRejectedBeforeStorage(byte[] bytes) {
        var file = new MockMultipartFile("file", "image.webp", "image/webp", bytes);
        assertThatThrownBy(() -> service.uploadFile(file, "content"))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).getCode()).isEqualTo(6002));
        verifyNoInteractions(config, client);
    }

    private static Stream<byte[]> invalidWebpHeaders() {
        return Stream.of(new byte[]{'R','I','F','F','W','E','B','P'},
                new byte[]{'R','I','F','F',0,0,0,0,'W','E','B'},
                new byte[]{'R','I','F','F',0,0,0,0,'W','A','V','E'},
                new byte[]{'R','I','F','F'});
    }

    private byte[] webp() throws IOException {
        try (var stream = getClass().getResourceAsStream("/uploads/valid.webp")) {
            assertThat(stream).isNotNull();
            return stream.readAllBytes();
        }
    }

    private void assertAccepted(MockMultipartFile file) {
        when(config.getOssClient()).thenReturn(client);
        when(config.getBucketName()).thenReturn("test-bucket");
        when(config.getEndpoint()).thenReturn("http://127.0.0.1:19000");
        when(config.getCustomDomain()).thenReturn("http://127.0.0.1:19000/test-bucket");
        assertThat(service.uploadFile(file, "content")).startsWith("http://127.0.0.1:19000/test-bucket/content/");
        verify(client).putObject(eq("test-bucket"), startsWith("content/"), any(InputStream.class),
                argThat((ObjectMetadata metadata) -> metadata.getContentLength() == file.getSize()
                        && file.getContentType().equals(metadata.getContentType())));
    }
}
