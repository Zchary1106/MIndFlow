package com.enterprise.scheduler.job;

import com.enterprise.scheduler.domain.entity.Task;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * HTTP Callback Job
 * Executes HTTP requests to external endpoints
 */
@Slf4j
@Component
public class HttpCallbackJob extends BaseJob {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected String doExecute(Task task, JobDataMap dataMap) throws Exception {
        String config = task.getConfig();
        if (config == null || config.isEmpty()) {
            throw new IllegalArgumentException("Task config is required for HTTP callback job");
        }

        JsonNode configNode = objectMapper.readTree(config);

        String url = getRequiredField(configNode, "url");
        String method = configNode.has("method") ? configNode.get("method").asText() : "GET";
        String body = configNode.has("body") ? configNode.get("body").toString() : null;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        if (configNode.has("headers")) {
            JsonNode headersNode = configNode.get("headers");
            headersNode.fields().forEachRemaining(entry ->
                    headers.add(entry.getKey(), entry.getValue().asText()));
        }

        log.info("Executing HTTP {} request to: {}", method, url);

        HttpEntity<String> entity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response;

        switch (method.toUpperCase()) {
            case "POST":
                response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
                break;
            case "PUT":
                response = restTemplate.exchange(url, HttpMethod.PUT, entity, String.class);
                break;
            case "DELETE":
                response = restTemplate.exchange(url, HttpMethod.DELETE, entity, String.class);
                break;
            case "GET":
            default:
                response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
                break;
        }

        if (response.getStatusCode().is2xxSuccessful()) {
            log.info("HTTP callback successful, status: {}", response.getStatusCode());
            return String.format("HTTP %s %s - Status: %s, Response: %s",
                    method, url, response.getStatusCode(),
                    truncate(response.getBody(), 500));
        } else {
            throw new RuntimeException("HTTP callback failed with status: " + response.getStatusCode());
        }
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
