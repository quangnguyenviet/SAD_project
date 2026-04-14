package com.example.core_management_service.controller;

import com.example.core_management_service.entity.LabelClass;
import com.example.core_management_service.entity.enums.LabelClassType;
import com.example.core_management_service.repository.LabelClassRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/label-classes")
@RequiredArgsConstructor
//@CrossOrigin(origins = "*")
public class LabelClassController {

    private final LabelClassRepository labelClassRepository;

    @GetMapping
    public List<LabelClass> getLabelClasses(
            @RequestParam(value = "type", required = false) LabelClassType type
    ) {
        if (type == null) {
            return labelClassRepository.findAll();
        }
        return labelClassRepository.findByType(type);
    }
}
