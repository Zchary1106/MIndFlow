package com.enterprise.scheduler;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Task Scheduler Service Application
 * Quartz-based distributed task scheduling service
 */
@SpringBootApplication
@ComponentScan(
    basePackages = {"com.enterprise.scheduler", "com.enterprise.common"},
    excludeFilters = {
        @ComponentScan.Filter(type = FilterType.REGEX, pattern = "com\\.enterprise\\.common\\.security\\.(filter|config)\\..*")
    }
)
@EnableDiscoveryClient
@EnableFeignClients
@EnableAsync
@MapperScan({"com.enterprise.scheduler.mapper", "com.enterprise.common.security.mapper"})
public class TaskSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskSchedulerApplication.class, args);
        System.out.println("==========================================");
        System.out.println("  Task Scheduler Service Started!");
        System.out.println("==========================================");
    }
}
