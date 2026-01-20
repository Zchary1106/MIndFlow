package com.enterprise.scheduler.job;

import com.enterprise.scheduler.domain.entity.Task;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Message Queue Job
 * Sends messages to RabbitMQ queues
 */
@Slf4j
@Component
public class MessageQueueJob extends BaseJob {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected String doExecute(Task task, JobDataMap dataMap) throws Exception {
        String config = task.getConfig();
        if (config == null || config.isEmpty()) {
            throw new IllegalArgumentException("Task config is required for message queue job");
        }

        JsonNode configNode = objectMapper.readTree(config);

        String exchange = configNode.has("exchange") ? configNode.get("exchange").asText() : "";
        String routingKey = getRequiredField(configNode, "routingKey");
        String message = getRequiredField(configNode, "message");

        log.info("Sending message to exchange: {}, routingKey: {}", exchange, routingKey);

        if (exchange.isEmpty()) {
            // Direct queue send
            rabbitTemplate.convertAndSend(routingKey, message);
        } else {
            // Exchange with routing key
            rabbitTemplate.convertAndSend(exchange, routingKey, message);
        }

        log.info("Message sent successfully");
        return String.format("Message sent to %s/%s: %s",
                exchange.isEmpty() ? "(direct)" : exchange,
                routingKey,
                truncate(message, 200));
    }

    private String getRequiredField(JsonNode node, String field) {
        if (!node.has(field) || node.get(field).isNull()) {
            throw new IllegalArgumentException("Required field missing: " + field);
        }
        return node.get(field).asText();
    }

    private String truncate(String str, int maxLength) {
        if (str == null) return null;
        return str.length() > maxLength ? str.substring(0, maxLength) + "..." : str;
    }
}
