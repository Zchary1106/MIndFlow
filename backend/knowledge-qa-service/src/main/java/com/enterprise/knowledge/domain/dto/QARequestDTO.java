package com.enterprise.knowledge.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * QA request DTO
 */
@Data
@Schema(description = "Question and Answer Request")
public class QARequestDTO {

    @NotBlank(message = "Question cannot be empty")
    @Size(min = 1, max = 2000, message = "Question must be between 1 and 2000 characters")
    @Schema(description = "User question", example = "What is the project about?", requiredMode = Schema.RequiredMode.REQUIRED)
    private String question;

    @Schema(description = "AI model to use", example = "claude", allowableValues = {"claude", "gpt"}, defaultValue = "claude")
    private String model = "claude";

    @Schema(description = "Maximum tokens in response", example = "1000", minimum = "100", maximum = "4000")
    private Integer maxTokens = 1000;

    @Schema(description = "Knowledge base ID", example = "1")
    private Long knowledgeBaseId;

    @Schema(description = "User ID (auto-filled from header)", hidden = true)
    private Long userId;
}
