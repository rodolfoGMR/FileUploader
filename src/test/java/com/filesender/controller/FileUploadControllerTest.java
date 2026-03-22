package com.filesender.controller;

import com.filesender.dto.FileUploadResponse;
import com.filesender.service.FileUploadService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FileUploadController.class)
class FileUploadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FileUploadService fileUploadService;

    @Test
    void uploadFile_shouldReturn200_whenFileIsValid() throws Exception {
        // Given
        MockMultipartFile mockFile = new MockMultipartFile(
                "file", "test.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Hello, World!".getBytes()
        );

        FileUploadResponse mockResponse = FileUploadResponse.builder()
                .id(1L)
                .fileName("test.txt")
                .s3Key("uploads/uuid/test.txt")
                .s3Bucket("my-bucket")
                .status("UPLOADED")
                .fileSize(13L)
                .message("File uploaded successfully")
                .build();

        when(fileUploadService.uploadFile(any())).thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(multipart("/api/files/upload").file(mockFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UPLOADED"))
                .andExpect(jsonPath("$.fileName").value("test.txt"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void uploadFile_shouldReturn400_whenFileIsEmpty() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.txt", MediaType.TEXT_PLAIN_VALUE, new byte[0]
        );

        mockMvc.perform(multipart("/api/files/upload").file(emptyFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERROR"));
    }

    @Test
    void getStatus_shouldReturn200_withStatusField() throws Exception {
        when(fileUploadService.getUploadStatus(1L)).thenReturn("UPLOADED");

        mockMvc.perform(get("/api/files/1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UPLOADED"))
                .andExpect(jsonPath("$.id").value("1"));
    }

    @Test
    void health_shouldReturn200() throws Exception {
        mockMvc.perform(get("/api/files/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
