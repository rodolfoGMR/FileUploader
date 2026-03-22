package com.filesender.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.filesender.dto.FileUploadEvent;
import com.filesender.dto.FileUploadResponse;
import com.filesender.infrastructure.KafkaProducerUtil;
import com.filesender.infrastructure.RedisUtil;
import com.filesender.infrastructure.S3ClientUtil;
import com.filesender.model.FileUploadRecord;
import com.filesender.repository.FileUploadRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Core service responsible for orchestrating file uploads.
 *
 * <p>Flow:
 * <ol>
 *   <li>Persist a pending record in MySQL</li>
 *   <li>Upload the file to AWS S3</li>
 *   <li>Update the record status to UPLOADED</li>
 *   <li>Publish a Kafka event to notify downstream consumers</li>
 *   <li>Cache the upload status in Redis</li>
 * </ol>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadService {

    private final FileUploadRepository fileUploadRepository;
    private final S3ClientUtil s3ClientUtil;
    private final KafkaProducerUtil kafkaProducerUtil;
    private final RedisUtil redisUtil;

    @Value("${aws.s3.bucket}")
    private String s3Bucket;

    @Value("${kafka.topics.file-uploaded}")
    private String fileUploadedTopic;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    /**
     * Processes a file upload end-to-end.
     *
     * @param file the multipart file received from the HTTP request
     * @return a {@link FileUploadResponse} with the result details
     * @throws IOException if the file cannot be read
     */
    public FileUploadResponse uploadFile(MultipartFile file) throws IOException {
        log.info("Starting upload process for file: {}", file.getOriginalFilename());

        // 1. Persist PENDING record in MySQL
        FileUploadRecord record = FileUploadRecord.builder()
                .fileName(generateSafeFileName(file.getOriginalFilename()))
                .originalName(file.getOriginalFilename())
                .s3Key("") // will be set after upload
                .s3Bucket(s3Bucket)
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .status(FileUploadRecord.UploadStatus.PENDING)
                .build();

        record = fileUploadRepository.save(record);
        log.info("Saved pending upload record with id={}", record.getId());

        try {
            // 2. Upload to S3
            record.setStatus(FileUploadRecord.UploadStatus.UPLOADING);
            fileUploadRepository.save(record);

            String s3Key = s3ClientUtil.uploadFile(file);
            record.setS3Key(s3Key);

            // 3. Update record status to UPLOADED
            record.setStatus(FileUploadRecord.UploadStatus.UPLOADED);
            record = fileUploadRepository.save(record);
            log.info("Upload record id={} updated to UPLOADED, s3Key={}", record.getId(), s3Key);

            // 4. Publish Kafka event
            FileUploadEvent event = FileUploadEvent.builder()
                    .uploadId(record.getId())
                    .fileName(record.getOriginalName())
                    .s3Key(s3Key)
                    .s3Bucket(s3Bucket)
                    .status("UPLOADED")
                    .fileSize(file.getSize())
                    .timestamp(LocalDateTime.now())
                    .build();

            String eventJson = objectMapper.writeValueAsString(event);
            kafkaProducerUtil.sendMessage(fileUploadedTopic, String.valueOf(record.getId()), eventJson);

            // 5. Cache status in Redis (TTL: 24 hours)
            redisUtil.set("upload:status:" + record.getId(), "UPLOADED", Duration.ofHours(24));
            redisUtil.set("upload:s3key:" + record.getId(), s3Key, Duration.ofHours(24));

            return FileUploadResponse.builder()
                    .id(record.getId())
                    .fileName(record.getOriginalName())
                    .s3Key(s3Key)
                    .s3Bucket(s3Bucket)
                    .status("UPLOADED")
                    .fileSize(file.getSize())
                    .message("File uploaded successfully")
                    .build();

        } catch (Exception e) {
            log.error("Upload failed for record id={}: {}", record.getId(), e.getMessage(), e);

            // Mark as FAILED in MySQL
            record.setStatus(FileUploadRecord.UploadStatus.FAILED);
            record.setErrorMessage(e.getMessage());
            fileUploadRepository.save(record);

            // Cache failure in Redis
            redisUtil.set("upload:status:" + record.getId(), "FAILED", Duration.ofHours(1));

            throw new IOException("File upload failed: " + e.getMessage(), e);
        }
    }

    /**
     * Returns the upload status, checking Redis cache first, then MySQL.
     *
     * @param uploadId the record ID
     * @return status string
     */
    public String getUploadStatus(Long uploadId) {
        return redisUtil.get("upload:status:" + uploadId)
                .orElseGet(() -> fileUploadRepository.findById(uploadId)
                        .map(r -> r.getStatus().name())
                        .orElse("NOT_FOUND"));
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private String generateSafeFileName(String originalName) {
        if (originalName == null) return "unknown";
        return originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
