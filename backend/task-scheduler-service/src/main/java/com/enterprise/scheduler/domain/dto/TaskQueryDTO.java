package com.enterprise.scheduler.domain.dto;

import lombok.Data;

/**
 * Task Query DTO for pagination and filtering
 */
@Data
public class TaskQueryDTO {

    /**
     * Page number (1-based)
     */
    private Integer pageNum = 1;

    /**
     * Page size
     */
    private Integer pageSize = 10;

    /**
     * Task name (fuzzy search)
     */
    private String name;

    /**
     * Task type filter
     */
    private String type;

    /**
     * Task status filter
     */
    private String status;

    /**
     * Creator ID filter
     */
    private Long creatorId;

    /**
     * Sort field
     */
    private String sortField = "createdAt";

    /**
     * Sort order (ASC/DESC)
     */
    private String sortOrder = "DESC";
}
