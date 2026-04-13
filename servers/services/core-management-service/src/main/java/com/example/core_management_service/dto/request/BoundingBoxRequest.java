package com.example.core_management_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BoundingBoxRequest {

    @NotBlank
    private String labelClass;

    @NotNull
    private Double bboxX;

    @NotNull
    private Double bboxY;

    @NotNull
    private Double bboxWidth;

    @NotNull
    private Double bboxHeight;
}
