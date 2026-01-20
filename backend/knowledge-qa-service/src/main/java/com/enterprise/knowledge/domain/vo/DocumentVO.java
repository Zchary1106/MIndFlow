package com.enterprise.knowledge.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Document VO for API response
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentVO {

    private Long id;

    private String title;

    private String fileName;

    private String fileType;

    private Long fileSize;

    private String path;

    private Long uploaderId;

    private String uploaderName;

    private String vectorStatus;

    private String vectorId;

    private String description;

    private String tags;

    private Integer downloadCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /**
     * Get formatted file size
     */
    public String getFileSizeFormatted() {
        if (fileSize == null) {
            return "0 B";
        }
        if (fileSize < 1024) {
            return fileSize + " B";
        } else if (fileSize < 1024 * 1024) {
            return String.format("%.2f KB", fileSize / 1024.0);
        } else if (fileSize < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", fileSize / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", fileSize / (1024.0 * 1024 * 1024));
        }
    }
}
