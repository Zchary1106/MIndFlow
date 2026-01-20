package com.enterprise.knowledge.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.enterprise.common.core.domain.R;
import com.enterprise.common.security.annotation.RequiresAuthentication;
import com.enterprise.common.security.utils.SecurityUtils;
import com.enterprise.knowledge.domain.dto.WorkflowDTO;
import com.enterprise.knowledge.domain.dto.WorkflowExecuteDTO;
import com.enterprise.knowledge.domain.vo.WorkflowExecutionVO;
import com.enterprise.knowledge.domain.vo.WorkflowVO;
import com.enterprise.knowledge.service.WorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 工作流管理控制器
 */
@Tag(name = "工作流管理", description = "工作流的创建、编辑、执行等操作")
@RestController
@RequestMapping("/api/workflows")
@RequiredArgsConstructor
public class WorkflowController {

    private final WorkflowService workflowService;

    @Operation(summary = "创建工作流")
    @PostMapping
    @RequiresAuthentication
    public R<WorkflowVO> create(@Valid @RequestBody WorkflowDTO dto) {
        Long userId = SecurityUtils.getUserId();
        return R.ok(workflowService.create(dto, userId));
    }

    @Operation(summary = "更新工作流")
    @PutMapping("/{id}")
    @RequiresAuthentication
    public R<WorkflowVO> update(
            @Parameter(description = "工作流ID") @PathVariable Long id,
            @Valid @RequestBody WorkflowDTO dto) {
        dto.setId(id);
        Long userId = SecurityUtils.getUserId();
        return R.ok(workflowService.update(dto, userId));
    }

    @Operation(summary = "获取工作流详情")
    @GetMapping("/{id}")
    @RequiresAuthentication
    public R<WorkflowVO> getById(@Parameter(description = "工作流ID") @PathVariable Long id) {
        return R.ok(workflowService.getById(id));
    }

    @Operation(summary = "分页查询工作流列表")
    @GetMapping
    @RequiresAuthentication
    public R<IPage<WorkflowVO>> page(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int pageSize,
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "状态") @RequestParam(required = false) String status,
            @Parameter(description = "是否只查询自己的") @RequestParam(defaultValue = "true") boolean onlyMine) {
        Long userId = onlyMine ? SecurityUtils.getUserId() : null;
        return R.ok(workflowService.page(pageNum, pageSize, keyword, status, userId));
    }

    @Operation(summary = "删除工作流")
    @DeleteMapping("/{id}")
    @RequiresAuthentication
    public R<Void> delete(@Parameter(description = "工作流ID") @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId();
        workflowService.delete(id, userId);
        return R.ok();
    }

    @Operation(summary = "发布工作流")
    @PostMapping("/{id}/publish")
    @RequiresAuthentication
    public R<WorkflowVO> publish(@Parameter(description = "工作流ID") @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId();
        return R.ok(workflowService.publish(id, userId));
    }

    @Operation(summary = "归档工作流")
    @PostMapping("/{id}/archive")
    @RequiresAuthentication
    public R<WorkflowVO> archive(@Parameter(description = "工作流ID") @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId();
        return R.ok(workflowService.archive(id, userId));
    }

    @Operation(summary = "执行工作流")
    @PostMapping("/{id}/execute")
    @RequiresAuthentication
    public R<WorkflowExecutionVO> execute(
            @Parameter(description = "工作流ID") @PathVariable Long id,
            @RequestBody WorkflowExecuteDTO dto) {
        dto.setWorkflowId(id);
        Long userId = SecurityUtils.getUserId();
        return R.ok(workflowService.execute(dto, userId));
    }

    @Operation(summary = "获取执行记录详情")
    @GetMapping("/executions/{executionId}")
    @RequiresAuthentication
    public R<WorkflowExecutionVO> getExecution(
            @Parameter(description = "执行记录ID") @PathVariable Long executionId) {
        return R.ok(workflowService.getExecution(executionId));
    }

    @Operation(summary = "分页查询执行记录")
    @GetMapping("/{id}/executions")
    @RequiresAuthentication
    public R<IPage<WorkflowExecutionVO>> pageExecutions(
            @Parameter(description = "工作流ID") @PathVariable Long id,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int pageSize) {
        return R.ok(workflowService.pageExecutions(id, pageNum, pageSize));
    }

    @Operation(summary = "复制工作流")
    @PostMapping("/{id}/copy")
    @RequiresAuthentication
    public R<WorkflowVO> copy(@Parameter(description = "工作流ID") @PathVariable Long id) {
        Long userId = SecurityUtils.getUserId();
        return R.ok(workflowService.copy(id, userId));
    }
}
