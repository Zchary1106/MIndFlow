package com.enterprise.knowledge.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Document upload DTO
 */
@Data
@Schema(description = "Document Upload Request")
public class DocumentUploadDTO {

    @NotBlank(message = "Title cannot be empty")
    @Size(min = 1, max = 255, message = "Title must be between 1 and 255 characters")
    @Schema(description = "Document title", example = "Enterprise Architecture Guide", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @NotNull(message = "File cannot be null")
    @Schema(description = "Document file (PDF, DOC, DOCX, TXT)", requiredMode = Schema.RequiredMode.REQUIRED)
    private MultipartFile file;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    @Schema(description = "Document description", example = "Architecture guidelines for enterprise applications")
    private String description;

    @Size(max = 200, message = "Tags cannot exceed 200 characters")
    @Schema(description = "Document tags (comma separated)", example = "architecture,guide,enterprise")
    private String tags;

    @Schema(description = "Uploader ID (auto-filled from header)", hidden = true)
    private Long uploaderId;
}
