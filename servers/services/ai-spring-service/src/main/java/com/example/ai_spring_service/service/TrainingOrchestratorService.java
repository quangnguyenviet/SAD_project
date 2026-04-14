package com.example.ai_spring_service.service;

import com.example.ai_spring_service.dto.TrainRoiRequest;
import com.example.ai_spring_service.dto.TrainingProgressResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TrainingOrchestratorService {

    private final Map<Long, JobState> jobs = new ConcurrentHashMap<>();

    @Value("${app.training.python-command:python}")
    private String pythonCommand;

    @Value("${app.training.script-path:scripts/train_roi.py}")
    private String scriptPath;

    @Value("${app.training.work-dir:}")
    private String workDir;

    @Value("${app.core-callback.base-url:http://localhost:8082}")
    private String coreCallbackBaseUrl;

    @Value("${app.core-callback.secret:dev-callback-secret}")
    private String coreCallbackSecret;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Pattern EPOCH_PATTERN = Pattern.compile("EPOCH\\s+(\\d+)\\/(\\d+)", Pattern.CASE_INSENSITIVE);

    public void startTraining(TrainRoiRequest request) {
        if (request == null || request.jobId() == null) {
            throw new IllegalArgumentException("Thiếu jobId");
        }

        JobState state = new JobState(request.jobId(), request.epochs() == null ? 1 : request.epochs());
        jobs.put(request.jobId(), state);

        CompletableFuture.runAsync(() -> runTrainingProcess(request, state));
    }

    public TrainingProgressResponse getProgress(Long jobId) {
        JobState state = jobs.get(jobId);
        if (state == null) {
            throw new IllegalArgumentException("Không tìm thấy job: " + jobId);
        }
        return new TrainingProgressResponse(
                state.status,
                state.currentEpoch,
                state.progressPercent,
                List.copyOf(state.logs),
                Map.copyOf(state.metrics),
                state.weightsPath
        );
    }

    private void runTrainingProcess(TrainRoiRequest request, JobState state) {
        state.status = "TRAINING";
        state.log("Bắt đầu train bằng ai-spring-service (ProcessBuilder)");

        try {
            String resolvedScript = resolveScriptPath();
            List<String> command = new ArrayList<>();
            command.add(pythonCommand);
            command.add(resolvedScript);
            command.add("--job-id");
            command.add(String.valueOf(request.jobId()));
            command.add("--dataset-path");
            command.add(request.datasetStorageUrl() == null ? "" : request.datasetStorageUrl());
            command.add("--data-yaml");
            command.add(request.dataYamlPath() == null ? "" : request.dataYamlPath());
            command.add("--model-architecture");
            command.add(request.modelArchitecture() == null ? "YOLOv8" : request.modelArchitecture());
            command.add("--epochs");
            command.add(String.valueOf(request.epochs() == null ? 1 : request.epochs()));
            command.add("--batch-size");
            command.add(String.valueOf(request.batchSize() == null ? 1 : request.batchSize()));
            command.add("--image-size");
            command.add(String.valueOf(request.imageSize() == null ? 640 : request.imageSize()));

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);

            if (workDir != null && !workDir.isBlank()) {
                processBuilder.directory(Paths.get(workDir).toFile());
            }

            Process process = processBuilder.start();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    handleLogLine(line, state);
                }
            }

            int exitCode = process.waitFor();
            if (exitCode == 0) {
                state.status = "COMPLETED";
                state.progressPercent = 100;
                state.currentEpoch = state.totalEpoch;
                state.log("Huấn luyện hoàn tất");
            } else {
                state.status = "FAILED";
                state.errorMessage = "Python process kết thúc với mã lỗi: " + exitCode;
                state.log("Python process kết thúc với mã lỗi: " + exitCode);
            }
        } catch (Exception ex) {
            state.status = "FAILED";
            state.errorMessage = ex.getMessage();
            state.log("Lỗi chạy training: " + ex.getMessage());
        } finally {
            notifyCoreCallback(request.jobId(), state);
        }
    }

    private void notifyCoreCallback(Long jobId, JobState state) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("status", state.status);
            payload.put("currentEpoch", state.currentEpoch);
            payload.put("progressPercent", state.progressPercent);
            payload.put("logs", state.logs);
            payload.put("metrics", state.metrics);
            payload.put("weightsPath", state.weightsPath);
            payload.put("errorMessage", state.errorMessage);

            String json = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(coreCallbackBaseUrl + "/api/training/roi/jobs/" + jobId + "/callback"))
                    .header("Content-Type", "application/json")
                    .header("X-Callback-Secret", coreCallbackSecret)
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();
            httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception ex) {
            state.log("Gửi callback về core thất bại: " + ex.getMessage());
        }
    }

    private void handleLogLine(String line, JobState state) {
        if (line == null || line.isBlank()) {
            return;
        }
        state.log(line);

        Matcher epochMatcher = EPOCH_PATTERN.matcher(line);
        if (epochMatcher.find()) {
            int epoch = Integer.parseInt(epochMatcher.group(1));
            int total = Integer.parseInt(epochMatcher.group(2));
            state.totalEpoch = Math.max(1, total);
            state.currentEpoch = Math.max(0, Math.min(epoch, state.totalEpoch));
            state.progressPercent = Math.min(100, (int) Math.round(state.currentEpoch * 100.0 / state.totalEpoch));
            return;
        }

        if (line.startsWith("WEIGHTS_PATH=")) {
            state.weightsPath = line.substring("WEIGHTS_PATH=".length()).trim();
            return;
        }

        if (line.startsWith("METRIC ")) {
            String body = line.substring("METRIC ".length()).trim();
            int idx = body.indexOf('=');
            if (idx > 0) {
                String key = body.substring(0, idx).trim();
                String value = body.substring(idx + 1).trim();
                state.metrics.put(key, value);
            }
        }
    }

    private String resolveScriptPath() {
        Path configured = Paths.get(scriptPath);
        if (configured.isAbsolute() && Files.exists(configured)) {
            return configured.toString();
        }

        Path projectRelative = Paths.get("servers", "services", "ai-spring-service").resolve(scriptPath).toAbsolutePath().normalize();
        if (Files.exists(projectRelative)) {
            return projectRelative.toString();
        }

        Path localRelative = Paths.get(scriptPath).toAbsolutePath().normalize();
        if (Files.exists(localRelative)) {
            return localRelative.toString();
        }

        throw new IllegalStateException("Không tìm thấy file python: " + scriptPath);
    }

    private static class JobState {
        private final Long jobId;
        private Integer totalEpoch;
        private Integer currentEpoch;
        private Integer progressPercent;
        private String status;
        private String weightsPath;
        private String errorMessage;
        private final List<String> logs;
        private final Map<String, Object> metrics;

        private JobState(Long jobId, Integer totalEpoch) {
            this.jobId = jobId;
            this.totalEpoch = totalEpoch;
            this.currentEpoch = 0;
            this.progressPercent = 0;
            this.status = "QUEUED";
            this.weightsPath = null;
            this.errorMessage = null;
            this.logs = new ArrayList<>();
            this.metrics = new LinkedHashMap<>();
            log("Job được tạo");
        }

        private void log(String message) {
            logs.add(LocalDateTime.now() + " - " + message);
            if (logs.size() > 300) {
                logs.remove(0);
            }
        }
    }
}
