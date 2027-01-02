package com.bharathome.database.controller;

import com.bharathome.database.dto.RoomMakeoverResponse;
import com.bharathome.database.exception.PlannerServiceException;
import com.bharathome.database.service.RoomMakeoverService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/room-makeover")
public class RoomMakeoverController {
    private final RoomMakeoverService roomMakeoverService;

    public RoomMakeoverController(RoomMakeoverService roomMakeoverService) {
        this.roomMakeoverService = roomMakeoverService;
    }

    @PostMapping("/generate")
    public ResponseEntity<?> generate(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "preferences", required = false) String preferences) {
        try {
            RoomMakeoverResponse response = roomMakeoverService.generate(image, preferences);
            return ResponseEntity.ok(response);
        } catch (PlannerServiceException exception) {
            return ResponseEntity.status(exception.getStatus()).body(Map.of("message", exception.getMessage()));
        }
    }
}
