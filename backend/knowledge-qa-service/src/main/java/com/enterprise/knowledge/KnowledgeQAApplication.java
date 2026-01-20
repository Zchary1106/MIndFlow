package com.enterprise.knowledge;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

/**
 * Knowledge QA Service Application
 * AI-powered document Q&A service
 */
@SpringBootApplication
@ComponentScan(
    basePackages = {"com.enterprise.knowledge", "com.enterprise.common"},
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.REGEX, pattern = "com\\.enterprise\\.common\\.security\\.(filter|config)\\..*")
    }
)
@EnableDiscoveryClient
@EnableFeignClients
@EnableCaching
@MapperScan({"com.enterprise.knowledge.mapper", "com.enterprise.knowledge.audit.mapper", "com.enterprise.common.security.mapper"})
public class KnowledgeQAApplication {

    public static void main(String[] args) {
        SpringApplication.run(KnowledgeQAApplication.class, args);
        System.out.println("========================================");
        System.out.println("  Knowledge QA Service Started");
        System.out.println("  Port: 8081");
        System.out.println("========================================");
    }
}
