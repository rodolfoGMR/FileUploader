package com.filesender.infrastructure;

import com.amazonaws.AmazonServiceException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.PutObjectRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

/**
 * Utility class for interacting with AWS S3.
 *
 * <p>Handles file uploads and generates unique S3 keys.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class S3ClientUtil {

    private final AmazonS3 amazonS3;

    @Value("${aws.s3.bucket}")
    private String defaultBucket;

    /**
     * Uploads a multipart file to S3 using the default bucket.
     * Generates a unique key using UUID + original file name.
     *
     * @param file the multipart file to upload
     * @return the S3 key of the uploaded object
     * @throws IOException             if the file cannot be read
     * @throws AmazonServiceException  if S3 returns an error
     */
    public String uploadFile(MultipartFile file) throws IOException {
        String s3Key = generateS3Key(file.getOriginalFilename());
        return uploadFile(defaultBucket, s3Key, file);
    }

    /**
     * Uploads a multipart file to a specific S3 bucket with a given key.
     *
     * @param bucketName the target S3 bucket
     * @param s3Key      the object key inside the bucket
     * @param file       the multipart file to upload
     * @return the S3 key of the uploaded object
     * @throws IOException if the file cannot be read
     */
    public String uploadFile(String bucketName, String s3Key, MultipartFile file) throws IOException {
        log.info("Uploading file [{}] to S3 bucket [{}] with key [{}]",
                file.getOriginalFilename(), bucketName, s3Key);

        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(file.getSize());
        if (file.getContentType() != null) {
            metadata.setContentType(file.getContentType());
        }

        PutObjectRequest request = new PutObjectRequest(bucketName, s3Key, file.getInputStream(), metadata);
        amazonS3.putObject(request);

        log.info("File uploaded successfully to s3://{}/{}", bucketName, s3Key);
        return s3Key;
    }

    /**
     * Checks if a given object exists in S3.
     *
     * @param bucketName the bucket to check
     * @param s3Key      the object key
     * @return true if the object exists
     */
    public boolean objectExists(String bucketName, String s3Key) {
        try {
            amazonS3.getObjectMetadata(bucketName, s3Key);
            return true;
        } catch (AmazonServiceException e) {
            if (e.getStatusCode() == 404) {
                return false;
            }
            throw e;
        }
    }

    /**
     * Returns the public URL of an S3 object (only useful for public buckets / pre-signed URLs).
     *
     * @param bucketName the bucket
     * @param s3Key      the object key
     * @return the URL as a String
     */
    public String getObjectUrl(String bucketName, String s3Key) {
        return amazonS3.getUrl(bucketName, s3Key).toString();
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private String generateS3Key(String originalFileName) {
        String uuid = UUID.randomUUID().toString();
        String safeName = originalFileName != null
                ? originalFileName.replaceAll("[^a-zA-Z0-9._-]", "_")
                : "unknown";
        return "uploads/" + uuid + "/" + safeName;
    }
}
