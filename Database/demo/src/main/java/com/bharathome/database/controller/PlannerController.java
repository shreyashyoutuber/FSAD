package com.bharathome.database.controller;

import com.bharathome.database.dto.PlannerGenerationRequest;
import com.bharathome.database.dto.PlannerExteriorResponse;
import com.bharathome.database.dto.PlannerLayoutResponse;
import com.bharathome.database.exception.PlannerServiceException;
import com.bharathome.database.service.PlannerAiService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/planner")
public class PlannerController {
    private final PlannerAiService plannerAiService;

    public PlannerController(PlannerAiService plannerAiService) {
        this.plannerAiService = plannerAiService;
    }

    @PostMapping("/generate")
    public ResponseEntity<?> generate(@Valid @RequestBody PlannerGenerationRequest request) {
        try {
            PlannerLayoutResponse response = plannerAiService.generate(request);
            return ResponseEntity.ok(response);
        } catch (PlannerServiceException exception) {
            return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
        }
    }

    @PostMapping("/exterior")
    public ResponseEntity<?> generateExterior(@Valid @RequestBody PlannerGenerationRequest request) {
        try {
            PlannerExteriorResponse response = plannerAiService.generateExterior(request);
            return ResponseEntity.ok(response);
        } catch (PlannerServiceException exception) {
            return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
        }
    }
}
