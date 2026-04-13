package com.example.ai_spring_service.dto;

import java.util.List;
import java.util.Map;

public record TrainingProgressResponse(
        String status,
        Integer currentEpoch,
        Integer progressPercent,
        List<String> logs,
        Map<String, Object> metrics,
        String weightsPath
) {
}
