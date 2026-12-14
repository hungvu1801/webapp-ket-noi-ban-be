package com.hutech.matching.service;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Service
@Profile("!test")
public class S3PhotoStorage implements PhotoStorage {

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final S3Client s3;
    private final String bucket;
    private final String publicBaseUrl;
    private volatile boolean bucketReady;

    public S3PhotoStorage(S3Client s3,
                          @Value("${app.s3.bucket}") String bucket,
                          @Value("${app.s3.public-base-url}") String publicBaseUrl) {
        this.s3 = s3;
        this.bucket = bucket;
        this.publicBaseUrl = stripTrailingSlash(publicBaseUrl);
    }

    @Override
    public String store(Long userId, MultipartFile file) {
        String contentType = file.getContentType();
        String extension = contentType == null ? null : EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new BusinessException("Photo must be a JPEG, PNG, or WebP image.");
        }
        try {
            return storeBytes(userId, file.getBytes(), contentType);
        } catch (IOException ex) {
            throw new BusinessException("Could not store photo: " + ex.getMessage());
        }
    }

    @Override
    public String storeBytes(Long userId, byte[] content, String contentType) {
        String extension = contentType == null ? null : EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new BusinessException("Photo must be a JPEG, PNG, or WebP image.");
        }
        if (content == null || content.length == 0) {
            throw new BusinessException("Photo is empty.");
        }
        ensureBucket();
        String key = "users/" + userId + "/" + UUID.randomUUID() + "." + extension;
        try {
            s3.putObject(PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(contentType)
                    .contentLength((long) content.length)
                    .build(), RequestBody.fromBytes(content));
        } catch (SdkClientException ex) {
            throw new BusinessException("Could not store photo: " + ex.getMessage());
        }
        return PhotoUrls.MEDIA_PREFIX + key;
    }

    @Override
    public StoredPhoto load(String key) {
        if (!PhotoUrls.isAllowedKey(key)) {
            throw new ResourceNotFoundException("Photo not found");
        }
        try {
            ResponseBytes<GetObjectResponse> object = s3.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucket).key(key).build());
            String type = object.response().contentType();
            if (type == null || type.isBlank()) {
                type = typeForKey(key);
            }
            return new StoredPhoto(object.asByteArray(), type);
        } catch (NoSuchKeyException ex) {
            throw new ResourceNotFoundException("Photo not found");
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new ResourceNotFoundException("Photo not found");
            }
            throw new BusinessException("Could not load photo: " + ex.getMessage());
        } catch (SdkClientException ex) {
            throw new BusinessException("Could not load photo: " + ex.getMessage());
        }
    }

    @Override
    public void delete(String url) {
        String key = PhotoUrls.objectKey(url, publicBaseUrl);
        if (!PhotoUrls.isAllowedKey(key)) {
            return;
        }
        try {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (SdkClientException ex) {
            throw new BusinessException("Could not delete photo: " + ex.getMessage());
        }
    }

    private void ensureBucket() {
        if (bucketReady) {
            return;
        }
        synchronized (this) {
            if (bucketReady) {
                return;
            }
            try {
                if (!bucketExists()) {
                    s3.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
                }
                bucketReady = true;
            } catch (SdkClientException ex) {
                throw new BusinessException("Could not reach photo storage: " + ex.getMessage());
            }
        }
    }

    private boolean bucketExists() {
        try {
            s3.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            return true;
        } catch (NoSuchBucketException ex) {
            return false;
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                return false;
            }
            throw ex;
        }
    }

    private static String typeForKey(String key) {
        if (key.endsWith(".png")) {
            return "image/png";
        }
        if (key.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }

    private static String stripTrailingSlash(String value) {
        if (value != null && value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
