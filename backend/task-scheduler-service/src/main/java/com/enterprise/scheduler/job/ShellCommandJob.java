package com.enterprise.scheduler.job;

import com.enterprise.scheduler.domain.entity.Task;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/**
 * Shell Command Job
 * Executes shell commands on the server
 */
@Slf4j
@Component
public class ShellCommandJob extends BaseJob {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected String doExecute(Task task, JobDataMap dataMap) throws Exception {
        String config = task.getConfig();
        if (config == null || config.isEmpty()) {
            throw new IllegalArgumentException("Task config is required for shell command job");
        }

        JsonNode configNode = objectMapper.readTree(config);

        String command = getRequiredField(configNode, "command");
        int timeout = configNode.has("timeout") ? configNode.get("timeout").asInt() : 300; // default 5 minutes
        String workDir = configNode.has("workDir") ? configNode.get("workDir").asText() : null;

        log.info("Executing shell command: {}", command);

        ProcessBuilder processBuilder = new ProcessBuilder();

        // Set working directory if specified
        if (workDir != null && !workDir.isEmpty()) {
            processBuilder.directory(new java.io.File(workDir));
        }

        // Determine OS and set appropriate shell
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) {
            processBuilder.command("cmd.exe", "/c", command);
        } else {
            processBuilder.command("sh", "-c", command);
        }

        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
                // Limit output size
                if (output.length() > 10000) {
                    output.append("...(output truncated)");
                    break;
                }
            }
        }

        boolean finished = process.waitFor(timeout, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new RuntimeException("Command timed out after " + timeout + " seconds");
        }

        int exitCode = process.exitValue();
        log.info("Shell command completed with exit code: {}", exitCode);

        if (exitCode != 0) {
            throw new RuntimeException("Command failed with exit code: " + exitCode + "\nOutput: " + output);
        }

        return "Exit code: " + exitCode + "\nOutput:\n" + output;
    }

    private String getRequiredField(JsonNode node, String field) {
        if (!node.has(field) || node.get(field).isNull()) {
            throw new IllegalArgumentException("Required field missing: " + field);
        }
        return node.get(field).asText();
    }
}
