package com.enterprise.knowledge.service;

import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.knowledge.client.AIServiceClient;
import com.enterprise.knowledge.config.MinIOConfig;
import com.enterprise.knowledge.domain.dto.DocumentUploadDTO;
import com.enterprise.knowledge.domain.entity.Document;
import com.enterprise.knowledge.mapper.DocumentMapper;
import com.enterprise.knowledge.service.impl.DocumentServiceImpl;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for DocumentService
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DocumentService Unit Tests")
class DocumentServiceTest {

    @Mock
    private DocumentMapper documentMapper;

    @Mock
    private MinioClient minioClient;

    @Mock
    private MinIOConfig minioConfig;

    @Mock
    private AIServiceClient aiServiceClient;

    @InjectMocks
    private DocumentServiceImpl documentService;

    private DocumentUploadDTO validUploadDTO;
    private MockMultipartFile mockFile;

    @BeforeEach
    void setUp() {
        mockFile = new MockMultipartFile(
                "file",
                "test-document.txt",
                "text/plain",
                "This is test content for the document.".getBytes()
        );

        validUploadDTO = new DocumentUploadDTO();
        validUploadDTO.setTitle("Test Document");
        validUploadDTO.setFile(mockFile);
        validUploadDTO.setDescription("Test description");
        validUploadDTO.setTags("test,unit");
        validUploadDTO.setUploaderId(1L);
    }

    @Test
    @DisplayName("Should upload document successfully")
    void uploadDocument_WithValidFile_ReturnsDocument() throws Exception {
        // Given
        when(minioConfig.getBucketName()).thenReturn("test-bucket");
        when(documentMapper.insert(any(Document.class))).thenReturn(1);
        when(aiServiceClient.getEmbedding(anyString())).thenReturn(new float[]{0.1f, 0.2f});

        // When
        Document result = documentService.uploadDocument(validUploadDTO);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Test Document");
        assertThat(result.getFileName()).isEqualTo("test-document.txt");
        assertThat(result.getFileType()).isEqualTo("TXT");
        assertThat(result.getVectorStatus()).isEqualTo("PENDING");

        verify(minioClient).putObject(any(PutObjectArgs.class));
        verify(documentMapper).insert(any(Document.class));
    }

    @Test
    @DisplayName("Should throw exception for empty file")
    void uploadDocument_WithEmptyFile_ThrowsBusinessException() {
        // Given
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.txt",
                "text/plain",
                new byte[0]
        );
        validUploadDTO.setFile(emptyFile);

        // When & Then
        assertThatThrownBy(() -> documentService.uploadDocument(validUploadDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("empty");
    }

    @Test
    @DisplayName("Should handle MinIO upload failure")
    void uploadDocument_WhenMinioFails_ThrowsBusinessException() throws Exception {
        // Given
        when(minioConfig.getBucketName()).thenReturn("test-bucket");
        doThrow(new RuntimeException("MinIO connection failed"))
                .when(minioClient).putObject(any(PutObjectArgs.class));

        // When & Then
        assertThatThrownBy(() -> documentService.uploadDocument(validUploadDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Failed to upload document");
    }

    @Test
    @DisplayName("Should extract correct file extension")
    void uploadDocument_ExtractsFileExtension() throws Exception {
        // Given
        MockMultipartFile pdfFile = new MockMultipartFile(
                "file",
                "document.pdf",
                "application/pdf",
                "PDF content".getBytes()
        );
        validUploadDTO.setFile(pdfFile);
        
        when(minioConfig.getBucketName()).thenReturn("test-bucket");
        when(documentMapper.insert(any(Document.class))).thenReturn(1);

        // When
        Document result = documentService.uploadDocument(validUploadDTO);

        // Then
        assertThat(result.getFileType()).isEqualTo("PDF");
    }

    @Test
    @DisplayName("Should set initial download count to zero")
    void uploadDocument_SetsDownloadCountToZero() throws Exception {
        // Given
        when(minioConfig.getBucketName()).thenReturn("test-bucket");
        when(documentMapper.insert(any(Document.class))).thenReturn(1);

        // When
        Document result = documentService.uploadDocument(validUploadDTO);

        // Then
        assertThat(result.getDownloadCount()).isZero();
    }
}
