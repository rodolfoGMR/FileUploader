package com.filesender.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * DTO representing a file upload event published to Kafka.
 */
@Data
@Builder
public class FileUploadEvent {

    private Long uploadId;
    private String fileName;
    private String s3Key;
    private String s3Bucket;
    private String status;
    private Long fileSize;
    private LocalDateTime timestamp;
}
