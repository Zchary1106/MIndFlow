package com.enterprise.gateway.config;

import com.alibaba.csp.sentinel.adapter.gateway.common.SentinelGatewayConstants;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiDefinition;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiPathPredicateItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiPredicateItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.GatewayApiDefinitionManager;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayFlowRule;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayRuleManager;
import com.alibaba.csp.sentinel.adapter.gateway.sc.SentinelGatewayFilter;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.GatewayCallbackManager;
import com.alibaba.csp.sentinel.adapter.gateway.sc.exception.SentinelGatewayBlockExceptionHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.reactive.result.view.ViewResolver;

import jakarta.annotation.PostConstruct;
import java.util.*;

/**
 * Sentinel 限流配置
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Configuration
public class SentinelConfig {

    @PostConstruct
    public void init() {
        initCustomizedApis();
        initGatewayRules();
        initBlockHandler();
        log.info("Sentinel gateway rules initialized");
    }

    /**
     * Sentinel 全局过滤器
     */
    @Bean("customSentinelGatewayFilter")
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public GlobalFilter sentinelGatewayFilter() {
        return new SentinelGatewayFilter();
    }

    /**
     * Sentinel 异常处理器
     */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public SentinelGatewayBlockExceptionHandler sentinelGatewayBlockExceptionHandler(
            ObjectProvider<List<ViewResolver>> viewResolversProvider,
            ServerCodecConfigurer serverCodecConfigurer) {
        return new SentinelGatewayBlockExceptionHandler(
                viewResolversProvider.getIfAvailable(Collections::emptyList),
                serverCodecConfigurer);
    }

    /**
     * 定义 API 分组
     */
    private void initCustomizedApis() {
        Set<ApiDefinition> definitions = new HashSet<>();

        // 认证相关 API
        ApiDefinition authApi = new ApiDefinition("auth_api")
            .setPredicateItems(new HashSet<ApiPredicateItem>() {{
                add(new ApiPathPredicateItem().setPattern("/api/auth/**")
                    .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_PREFIX));
            }});
        definitions.add(authApi);

        // 问答相关 API
        ApiDefinition qaApi = new ApiDefinition("qa_api")
            .setPredicateItems(new HashSet<ApiPredicateItem>() {{
                add(new ApiPathPredicateItem().setPattern("/api/qa/**")
                    .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_PREFIX));
            }});
        definitions.add(qaApi);

        // Agent 相关 API
        ApiDefinition agentApi = new ApiDefinition("agent_api")
            .setPredicateItems(new HashSet<ApiPredicateItem>() {{
                add(new ApiPathPredicateItem().setPattern("/api/agent/**")
                    .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_PREFIX));
            }});
        definitions.add(agentApi);

        // 文档相关 API
        ApiDefinition documentApi = new ApiDefinition("document_api")
            .setPredicateItems(new HashSet<ApiPredicateItem>() {{
                add(new ApiPathPredicateItem().setPattern("/api/documents/**")
                    .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_PREFIX));
            }});
        definitions.add(documentApi);

        // 任务相关 API
        ApiDefinition taskApi = new ApiDefinition("task_api")
            .setPredicateItems(new HashSet<ApiPredicateItem>() {{
                add(new ApiPathPredicateItem().setPattern("/api/tasks/**")
                    .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_PREFIX));
            }});
        definitions.add(taskApi);

        GatewayApiDefinitionManager.loadApiDefinitions(definitions);
        log.info("Loaded {} API definitions", definitions.size());
    }

    /**
     * 定义限流规则
     */
    private void initGatewayRules() {
        Set<GatewayFlowRule> rules = new HashSet<>();

        // 认证 API 限流 - 防止暴力破解
        // 每秒最多 10 次登录尝试
        rules.add(new GatewayFlowRule("auth_api")
            .setCount(10)
            .setIntervalSec(1)
            .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME));

        // 问答 API 限流 - 保护 AI 服务
        // 每秒最多 20 次问答请求
        rules.add(new GatewayFlowRule("qa_api")
            .setCount(20)
            .setIntervalSec(1)
            .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME));

        // Agent API 限流
        // 每秒最多 30 次请求
        rules.add(new GatewayFlowRule("agent_api")
            .setCount(30)
            .setIntervalSec(1)
            .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME));

        // 文档 API 限流
        // 每秒最多 50 次请求
        rules.add(new GatewayFlowRule("document_api")
            .setCount(50)
            .setIntervalSec(1)
            .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME));

        // 任务 API 限流
        // 每秒最多 30 次请求
        rules.add(new GatewayFlowRule("task_api")
            .setCount(30)
            .setIntervalSec(1)
            .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME));

        // 全局默认限流 - 针对所有路由
        // 每秒最多 100 次请求
        rules.add(new GatewayFlowRule("knowledge-qa-service")
            .setCount(100)
            .setIntervalSec(1)
            .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_ROUTE_ID));

        GatewayRuleManager.loadRules(rules);
        log.info("Loaded {} gateway flow rules", rules.size());
    }

    /**
     * 自定义限流响应
     */
    private void initBlockHandler() {
        BlockRequestHandler blockRequestHandler = (exchange, t) -> {
            log.warn("Request blocked by Sentinel: {}", exchange.getRequest().getPath());
            
            Map<String, Object> response = new HashMap<>();
            response.put("code", 429);
            response.put("message", "请求过于频繁，请稍后重试");
            response.put("timestamp", System.currentTimeMillis());
            response.put("path", exchange.getRequest().getPath().value());
            
            return ServerResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue(response));
        };
        
        GatewayCallbackManager.setBlockHandler(blockRequestHandler);
    }
}
