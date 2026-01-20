package com.enterprise.knowledge.controller;

import com.enterprise.common.core.domain.Result;
import com.enterprise.knowledge.agent.model.AgentContext;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.service.AgentService;
import com.enterprise.knowledge.domain.dto.CustomAgentDTO;
import com.enterprise.knowledge.domain.vo.CustomAgentVO;
import com.enterprise.knowledge.service.CustomAgentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Agent 控制器
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
@Tag(name = "Agent", description = "AI Agent 管理接口")
public class AgentController {

    private final AgentService agentService;
    private final CustomAgentService customAgentService;

    /**
     * 执行 Agent 任务
     */
    @PostMapping("/execute")
    @Operation(summary = "执行 Agent 任务", description = "提交任务给指定或自动选择的 Agent 执行")
    public Result<AgentResult> executeTask(@RequestBody AgentTaskRequest request) {
        log.info("Execute agent task: input={}, agentType={}", request.getInput(), request.getAgentType());
        
        AgentResult result = agentService.executeTask(
            request.getInput(),
            request.getAgentType(),
            request.getUserId(),
            request.getParams()
        );
        
        return Result.success(result);
    }

    /**
     * 异步执行 Agent 任务
     */
    @PostMapping("/execute/async")
    @Operation(summary = "异步执行 Agent 任务", description = "异步提交任务，立即返回任务ID")
    public Result<Map<String, String>> executeTaskAsync(@RequestBody AgentTaskRequest request) {
        log.info("Execute agent task async: input={}, agentType={}", request.getInput(), request.getAgentType());
        
        CompletableFuture<AgentResult> future = agentService.executeTaskAsync(
            request.getInput(),
            request.getAgentType(),
            request.getUserId(),
            request.getParams()
        );
        
        // 返回任务ID，后续可以查询结果
        return Result.success(Map.of("taskId", request.getInput().hashCode() + "-" + System.currentTimeMillis()));
    }

    /**
     * 智能对话
     */
    @PostMapping("/chat")
    @Operation(summary = "智能对话", description = "与 Agent 进行对话，自动选择合适的 Agent 处理")
    public Result<AgentResult> chat(@RequestBody ChatRequest request) {
        log.info("Agent chat: sessionId={}, message={}", request.getSessionId(), request.getMessage());
        
        AgentResult result = agentService.chat(
            request.getMessage(),
            request.getUserId(),
            request.getSessionId(),
            request.getHistory()
        );
        
        return Result.success(result);
    }

    /**
     * 获取所有 Agent 列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取 Agent 列表", description = "获取系统中所有可用的 Agent")
    public Result<List<Map<String, Object>>> listAgents() {
        return Result.success(agentService.listAgents());
    }

    /**
     * 获取 Agent 详情
     */
    @GetMapping("/{agentType}")
    @Operation(summary = "获取 Agent 详情", description = "获取指定类型 Agent 的详细信息")
    public Result<Map<String, Object>> getAgentDetail(@PathVariable String agentType) {
        Map<String, Object> detail = agentService.getAgentDetail(agentType);
        if (detail == null) {
            return Result.fail("Agent not found: " + agentType);
        }
        return Result.success(detail);
    }

    /**
     * 获取 Agent 类型列表
     */
    @GetMapping("/types")
    @Operation(summary = "获取 Agent 类型列表", description = "获取所有支持的 Agent 类型")
    public Result<List<Map<String, String>>> listAgentTypes() {
        return Result.success(agentService.listAgentTypes());
    }

    /**
     * 停止任务
     */
    @PostMapping("/task/{taskId}/stop")
    @Operation(summary = "停止任务", description = "停止正在执行的 Agent 任务")
    public Result<Boolean> stopTask(@PathVariable String taskId) {
        boolean stopped = agentService.stopTask(taskId);
        return Result.success(stopped);
    }

    /**
     * 获取运行中的任务
     */
    @GetMapping("/tasks/running")
    @Operation(summary = "获取运行中的任务", description = "获取当前正在执行的所有任务")
    public Result<List<Map<String, Object>>> getRunningTasks() {
        return Result.success(agentService.getRunningTasks());
    }

    // ==================== 自定义 Agent API ====================

    /**
     * 获取自定义 Agent 列表
     */
    @GetMapping("/custom/list")
    @Operation(summary = "获取自定义 Agent 列表", description = "获取当前用户可见的所有自定义 Agent")
    public Result<List<CustomAgentVO>> listCustomAgents(
            @RequestParam(required = false) Long userId) {
        // 如果没有 userId，返回公开的 Agent
        if (userId == null) {
            return Result.success(customAgentService.getPublicAgents());
        }
        return Result.success(customAgentService.getVisibleAgents(userId));
    }

    /**
     * 获取我创建的 Agent 列表
     */
    @GetMapping("/custom/my")
    @Operation(summary = "获取我的 Agent", description = "获取当前用户创建的所有 Agent")
    public Result<List<CustomAgentVO>> listMyAgents(@RequestParam Long userId) {
        return Result.success(customAgentService.getMyAgents(userId));
    }

    /**
     * 创建自定义 Agent
     */
    @PostMapping("/custom")
    @Operation(summary = "创建自定义 Agent", description = "创建一个新的自定义 Agent")
    public Result<CustomAgentVO> createCustomAgent(
            @Valid @RequestBody CustomAgentDTO dto,
            @RequestParam Long userId) {
        return Result.success(customAgentService.createAgent(dto, userId));
    }

    /**
     * 更新自定义 Agent
     */
    @PutMapping("/custom/{id}")
    @Operation(summary = "更新自定义 Agent", description = "更新指定的自定义 Agent")
    public Result<CustomAgentVO> updateCustomAgent(
            @PathVariable Long id,
            @Valid @RequestBody CustomAgentDTO dto,
            @RequestParam Long userId) {
        return Result.success(customAgentService.updateAgent(id, dto, userId));
    }

    /**
     * 删除自定义 Agent
     */
    @DeleteMapping("/custom/{id}")
    @Operation(summary = "删除自定义 Agent", description = "删除指定的自定义 Agent")
    public Result<Boolean> deleteCustomAgent(
            @PathVariable Long id,
            @RequestParam Long userId) {
        return Result.success(customAgentService.deleteAgent(id, userId));
    }

    /**
     * 获取自定义 Agent 详情
     */
    @GetMapping("/custom/{id}")
    @Operation(summary = "获取自定义 Agent 详情", description = "获取指定自定义 Agent 的详细信息")
    public Result<CustomAgentVO> getCustomAgentDetail(@PathVariable Long id) {
        CustomAgentVO vo = customAgentService.getAgentById(id);
        if (vo == null) {
            return Result.fail("Agent 不存在");
        }
        return Result.success(vo);
    }

    /**
     * 发布/取消发布 Agent
     */
    @PostMapping("/custom/{id}/publish")
    @Operation(summary = "发布 Agent", description = "设置 Agent 是否公开")
    public Result<Boolean> publishCustomAgent(
            @PathVariable Long id,
            @RequestParam boolean isPublic,
            @RequestParam Long userId) {
        return Result.success(customAgentService.publishAgent(id, isPublic, userId));
    }

    /**
     * 获取可用工具列表
     */
    @GetMapping("/tools")
    @Operation(summary = "获取可用工具列表", description = "获取自定义 Agent 可以使用的工具")
    public Result<List<Map<String, String>>> listAvailableTools() {
        return Result.success(List.of(
            Map.of("name", "knowledge_search", "description", "知识库搜索 - 从知识库中搜索相关内容"),
            Map.of("name", "document_summary", "description", "文档摘要 - 生成文档的摘要"),
            Map.of("name", "data_analysis", "description", "数据分析 - 分析数据并生成统计报告"),
            Map.of("name", "sql_query", "description", "SQL 查询 - 执行 SQL 查询获取数据"),
            Map.of("name", "web_scrape", "description", "网页抓取 - 从网页提取内容")
        ));
    }

    /**
     * Agent 任务请求
     */
    @lombok.Data
    public static class AgentTaskRequest {
        private String input;
        private String agentType;
        private Long userId;
        private Map<String, Object> params;
    }

    /**
     * 对话请求
     */
    @lombok.Data
    public static class ChatRequest {
        private String message;
        private Long userId;
        private String sessionId;
        private List<AgentContext.ChatMessage> history;
    }
}
