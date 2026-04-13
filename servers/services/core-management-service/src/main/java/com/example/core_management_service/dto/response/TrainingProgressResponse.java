package com.example.core_management_service.dto.response;

import com.example.core_management_service.entity.enums.TrainingJobStatus;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TrainingProgressResponse {
    private Long jobId;
    private TrainingJobStatus status;
    private Integer currentEpoch;
    private Integer totalEpoch;
    private Integer progressPercent;
    private List<String> logs;
}
