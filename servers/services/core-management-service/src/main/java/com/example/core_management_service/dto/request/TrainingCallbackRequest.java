package com.example.core_management_service.dto.request;

import java.util.List;
import java.util.Map;

public record TrainingCallbackRequest(
        String status,
        Integer currentEpoch,
        Integer progressPercent,
        List<String> logs,
        Map<String, Object> metrics,
        String weightsPath,
        String errorMessage
) {
}
