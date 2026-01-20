package com.enterprise.knowledge.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * QA response VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Question and Answer Response")
public class QAResponseVO {

    @Schema(description = "Original question", example = "What is the project about?")
    private String question;

    @Schema(description = "AI-generated answer", example = "This project is an MindFlow...")
    private String answer;

    @Schema(description = "List of source document references")
    private List<String> sourceDocuments;

    @Schema(description = "AI model used", example = "claude")
    private String model;

    @Schema(description = "Number of tokens used", example = "256")
    private Integer tokensUsed;

    @Schema(description = "Response time in milliseconds", example = "1523")
    private Integer responseTimeMs;
}
