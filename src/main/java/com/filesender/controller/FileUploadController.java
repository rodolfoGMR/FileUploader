package com.filesender.controller;

import com.filesender.dto.FileUploadResponse;
import com.filesender.service.FileUploadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * REST Controller for file upload operations.
 *
 * <p>Base path: {@code /api/files}</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileUploadController {

    private final FileUploadService fileUploadService;

    /**
     * Uploads a file to AWS S3.
     *
     * <p>Accepts a multipart form-data request with a field named {@code file}.</p>
     *
     * <pre>
     * POST /api/files/upload
     * Content-Type: multipart/form-data
     *
     * Body:
     *   file: &lt;binary data&gt;
     * </pre>
     *
     * @param file the multipart file to upload
     * @return {@link FileUploadResponse} with upload details
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileUploadResponse> uploadFile(
            @RequestParam("file") MultipartFile file) {

        log.info("Received upload request for file: {} (size={} bytes)",
                file.getOriginalFilename(), file.getSize());

        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(FileUploadResponse.builder()
                            .status("ERROR")
                            .message("File is empty")
                            .build());
        }

        try {
            FileUploadResponse response = fileUploadService.uploadFile(file);
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            log.error("Upload failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(FileUploadResponse.builder()
                            .status("FAILED")
                            .message("Upload failed: " + e.getMessage())
                            .build());
        }
    }

    /**
     * Gets the status of a file upload by its record ID.
     *
     * <pre>
     * GET /api/files/{id}/status
     * </pre>
     *
     * @param id the upload record ID
     * @return JSON with the status field
     */
    @GetMapping("/{id}/status")
    public ResponseEntity<Map<String, String>> getStatus(@PathVariable Long id) {
        String status = fileUploadService.getUploadStatus(id);
        return ResponseEntity.ok(Map.of("id", String.valueOf(id), "status", status));
    }

    /**
     * Health check endpoint.
     *
     * <pre>
     * GET /api/files/health
     * </pre>
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "file-uploader"));
    }
}
