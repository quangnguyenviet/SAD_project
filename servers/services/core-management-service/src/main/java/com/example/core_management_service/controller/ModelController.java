package com.example.core_management_service.controller;

import com.example.core_management_service.dto.response.ModelTypeItemResponse;
import com.example.core_management_service.service.ModelService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/models")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ModelController {

	private final ModelService modelService;

	@GetMapping("/types")
	public List<ModelTypeItemResponse> getModelTypes() {
		return modelService.getModelTypes();
	}
}
