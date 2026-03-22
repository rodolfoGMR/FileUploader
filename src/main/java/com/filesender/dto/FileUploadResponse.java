package com.filesender.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Response DTO returned after a file upload operation.
 */
@Data
@Builder
public class FileUploadResponse {

    private Long id;
    private String fileName;
    private String s3Key;
    private String s3Bucket;
    private String status;
    private Long fileSize;
    private String message;
}
