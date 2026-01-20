package com.enterprise.knowledge.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * QA History VO for API response
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QAHistoryVO {

    private Long id;

    private Long userId;

    private String question;

    private String answer;

    private String sourceDocuments;

    private String model;

    private Integer tokensUsed;

    private Integer responseTimeMs;

    private Integer rating;

    private String feedback;

    private LocalDateTime createdAt;

    /**
     * Get truncated question for display
     */
    public String getQuestionPreview() {
        if (question == null) {
            return "";
        }
        return question.length() > 100 ? question.substring(0, 100) + "..." : question;
    }

    /**
     * Get truncated answer for display
     */
    public String getAnswerPreview() {
        if (answer == null) {
            return "";
        }
        return answer.length() > 200 ? answer.substring(0, 200) + "..." : answer;
    }
}
