package com.filesender.repository;

import com.filesender.model.FileUploadRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for FileUploadRecord entities.
 */
@Repository
public interface FileUploadRepository extends JpaRepository<FileUploadRecord, Long> {

    /**
     * Find all records by a given upload status.
     */
    List<FileUploadRecord> findByStatus(FileUploadRecord.UploadStatus status);

    /**
     * Find a record by its S3 key.
     */
    Optional<FileUploadRecord> findByS3Key(String s3Key);

    /**
     * Find all records for a given original file name.
     */
    List<FileUploadRecord> findByOriginalName(String originalName);
}
