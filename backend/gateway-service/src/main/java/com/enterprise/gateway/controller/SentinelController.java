package com.enterprise.gateway.controller;

import com.alibaba.csp.sentinel.adapter.gateway.common.api.GatewayApiDefinitionManager;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayFlowRule;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayRuleManager;
import com.alibaba.csp.sentinel.slots.clusterbuilder.ClusterBuilderSlot;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Sentinel 限流监控控制器
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/sentinel")
public class SentinelController {

    /**
     * 获取所有限流规则
     */
    @GetMapping("/rules")
    public Mono<ResponseEntity<Map<String, Object>>> getRules() {
        Map<String, Object> result = new HashMap<>();
        
        Set<GatewayFlowRule> rules = GatewayRuleManager.getRules();
        List<Map<String, Object>> ruleList = rules.stream().map(rule -> {
            Map<String, Object> ruleMap = new HashMap<>();
            ruleMap.put("resource", rule.getResource());
            ruleMap.put("count", rule.getCount());
            ruleMap.put("intervalSec", rule.getIntervalSec());
            ruleMap.put("grade", rule.getGrade());
            ruleMap.put("controlBehavior", rule.getControlBehavior());
            ruleMap.put("burst", rule.getBurst());
            ruleMap.put("maxQueueingTimeoutMs", rule.getMaxQueueingTimeoutMs());
            return ruleMap;
        }).collect(Collectors.toList());
        
        result.put("rules", ruleList);
        result.put("count", ruleList.size());
        
        return Mono.just(ResponseEntity.ok(result));
    }

    /**
     * 获取 API 分组定义
     */
    @GetMapping("/apis")
    public Mono<ResponseEntity<Map<String, Object>>> getApis() {
        Map<String, Object> result = new HashMap<>();
        
        Set<String> apiNames = GatewayApiDefinitionManager.getApiDefinitions()
            .stream()
            .map(api -> api.getApiName())
            .collect(Collectors.toSet());
        
        result.put("apis", apiNames);
        result.put("count", apiNames.size());
        
        return Mono.just(ResponseEntity.ok(result));
    }

    /**
     * 动态更新限流规则
     */
    @PostMapping("/rules/update")
    public Mono<ResponseEntity<Map<String, Object>>> updateRule(@RequestBody RuleUpdateRequest request) {
        log.info("Updating rate limit rule: resource={}, count={}", request.getResource(), request.getCount());
        
        Set<GatewayFlowRule> rules = new HashSet<>(GatewayRuleManager.getRules());
        
        // 移除旧规则
        rules.removeIf(rule -> rule.getResource().equals(request.getResource()));
        
        // 添加新规则
        GatewayFlowRule newRule = new GatewayFlowRule(request.getResource())
            .setCount(request.getCount())
            .setIntervalSec(request.getIntervalSec() != null ? request.getIntervalSec() : 1);
        rules.add(newRule);
        
        GatewayRuleManager.loadRules(rules);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "规则已更新");
        result.put("resource", request.getResource());
        result.put("newCount", request.getCount());
        
        return Mono.just(ResponseEntity.ok(result));
    }

    /**
     * 获取限流统计信息
     */
    @GetMapping("/metrics")
    public Mono<ResponseEntity<Map<String, Object>>> getMetrics() {
        Map<String, Object> result = new HashMap<>();
        
        // 获取所有资源的统计信息
        List<Map<String, Object>> metrics = new ArrayList<>();
        
        GatewayRuleManager.getRules().forEach(rule -> {
            Map<String, Object> metric = new HashMap<>();
            metric.put("resource", rule.getResource());
            metric.put("limitCount", rule.getCount());
            metric.put("intervalSec", rule.getIntervalSec());
            
            // 获取实时统计（如果可用）
            try {
                var node = ClusterBuilderSlot.getClusterNode(rule.getResource());
                if (node != null) {
                    metric.put("passQps", node.passQps());
                    metric.put("blockQps", node.blockQps());
                    metric.put("totalQps", node.totalQps());
                    metric.put("avgRt", node.avgRt());
                }
            } catch (Exception e) {
                // 忽略统计获取失败
            }
            
            metrics.add(metric);
        });
        
        result.put("metrics", metrics);
        result.put("timestamp", System.currentTimeMillis());
        
        return Mono.just(ResponseEntity.ok(result));
    }

    /**
     * 规则更新请求
     */
    public static class RuleUpdateRequest {
        private String resource;
        private Double count;
        private Integer intervalSec;

        public String getResource() { return resource; }
        public void setResource(String resource) { this.resource = resource; }
        public Double getCount() { return count; }
        public void setCount(Double count) { this.count = count; }
        public Integer getIntervalSec() { return intervalSec; }
        public void setIntervalSec(Integer intervalSec) { this.intervalSec = intervalSec; }
    }
}
