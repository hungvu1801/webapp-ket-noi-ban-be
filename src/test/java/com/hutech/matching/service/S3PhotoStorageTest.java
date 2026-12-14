package com.hutech.matching.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class S3PhotoStorageTest {

    @Mock
    private S3Client s3;

    private S3PhotoStorage storage;

    @BeforeEach
    void setUp() {
        storage = new S3PhotoStorage(s3, "matching-photos", "http://localhost:4566/matching-photos");
    }

    @Test
    void storeBytes_returnsMediaPathForTheUploadedKey() {
        when(s3.headBucket(any(HeadBucketRequest.class))).thenReturn(HeadBucketResponse.builder().build());
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());

        String url = storage.storeBytes(3L, new byte[] {1, 2}, "image/png");

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(captor.capture(), any(RequestBody.class));
        String key = captor.getValue().key();
        assertThat(key).startsWith("users/3/").endsWith(".png");
        assertThat(PhotoUrls.isAllowedKey(key)).isTrue();
        assertThat(url).isEqualTo("/media/" + key);
        assertThat(captor.getValue().bucket()).isEqualTo("matching-photos");
    }

    @Test
    void delete_acceptsNewPathAndOldFlociUrl() {
        when(s3.deleteObject(any(DeleteObjectRequest.class))).thenReturn(DeleteObjectResponse.builder().build());
        String key = "users/3/abc.jpg";

        storage.delete("/media/" + key);
        storage.delete("http://localhost:4566/matching-photos/" + key);

        ArgumentCaptor<DeleteObjectRequest> captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3, times(2)).deleteObject(captor.capture());
        assertThat(captor.getAllValues()).extracting(DeleteObjectRequest::key).containsExactly(key, key);
    }

    @Test
    void delete_ignoresUrlsOutsidePhotoStorage() {
        storage.delete("/profileImage/a.jpg");
        verify(s3, never()).deleteObject(any(DeleteObjectRequest.class));
    }

    @Test
    void delete_usesConfiguredPublicBase() {
        when(s3.deleteObject(any(DeleteObjectRequest.class))).thenReturn(DeleteObjectResponse.builder().build());
        S3PhotoStorage custom = new S3PhotoStorage(s3, "matching-photos", "https://cdn.example.com/files/");

        custom.delete("https://cdn.example.com/files/users/9/abcdef.jpg");

        ArgumentCaptor<DeleteObjectRequest> captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3).deleteObject(captor.capture());
        assertThat(captor.getValue().key()).isEqualTo("users/9/abcdef.jpg");
    }
}
