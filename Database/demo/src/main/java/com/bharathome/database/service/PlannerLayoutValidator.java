package com.bharathome.database.service;

import com.bharathome.database.dto.PlannerGenerationRequest;
import com.bharathome.database.dto.PlannerLayoutResponse;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class PlannerLayoutValidator {
    private static final double EPSILON = 0.001;
    private static final int MAX_ROOMS = 60;
    private static final Set<String> ALLOWED_KINDS = Set.of(
            "living", "kitchen", "dining", "bedroom", "masterBedroom", "bathroom",
            "pooja", "study", "staircase", "parking", "balcony", "utility", "store", "garden", "custom");

    public List<String> validate(PlannerGenerationRequest request, PlannerLayoutResponse layout) {
        List<String> errors = new ArrayList<>();
        if (layout == null || layout.rooms() == null || layout.rooms().isEmpty()) {
            return List.of("The model did not return any rooms.");
        }
        if (layout.rooms().size() > MAX_ROOMS) {
            return List.of("The model returned too many rooms.");
        }

        Map<String, Integer> expected = new HashMap<>();
        Map<String, String> requestedNames = new HashMap<>();
        for (PlannerGenerationRequest.RoomRequirement room : request.rooms()) {
            String key = normalizeName(room.name());
            expected.merge(key, room.count(), Integer::sum);
            requestedNames.putIfAbsent(key, room.name().trim());
        }

        Map<String, Integer> actual = new HashMap<>();
        for (int i = 0; i < layout.rooms().size(); i++) {
            PlannerLayoutResponse.RoomPlacement room = layout.rooms().get(i);
            if (room == null) {
                errors.add("Room " + (i + 1) + " is missing.");
                continue;
            }
            if (room.kind() == null || !ALLOWED_KINDS.contains(room.kind())) {
                errors.add("Room " + (i + 1) + " has an unsupported type.");
                continue;
            }
            String roomName = room.name() == null || room.name().isBlank() ? "Room " + (i + 1) : room.name();
            if (room.name() == null || room.name().isBlank() || room.name().length() > 60) {
                errors.add("Room " + (i + 1) + " must have a name between 1 and 60 characters.");
            } else {
                String nameKey = normalizeName(room.name());
                actual.merge(nameKey, 1, Integer::sum);
                if (!expected.containsKey(nameKey)) {
                    errors.add("The model added an unrequested space: " + room.name() + ".");
                }
            }
            if (room.floor() < 1 || room.floor() > request.floors()) {
                errors.add(roomName + " is assigned to a floor outside the requested range.");
            }
            if (!Double.isFinite(room.xFt()) || !Double.isFinite(room.yFt())
                    || !Double.isFinite(room.widthFt()) || !Double.isFinite(room.lengthFt())
                    || room.widthFt() <= 0 || room.lengthFt() <= 0) {
                errors.add(roomName + " has invalid dimensions or coordinates.");
                continue;
            }
            if (room.xFt() < request.leftSetbackFt() - EPSILON
                    || room.yFt() < request.frontSetbackFt() - EPSILON
                    || room.xFt() + room.widthFt() > request.plotWidthFt() - request.rightSetbackFt() + EPSILON
                    || room.yFt() + room.lengthFt() > request.plotLengthFt() - request.rearSetbackFt() + EPSILON) {
                errors.add(roomName + " is outside the buildable area or inside a setback.");
            }

            for (int j = 0; j < i; j++) {
                PlannerLayoutResponse.RoomPlacement other = layout.rooms().get(j);
                if (other == null || room.floor() != other.floor()
                        || !Double.isFinite(other.xFt()) || !Double.isFinite(other.yFt())
                        || !Double.isFinite(other.widthFt()) || !Double.isFinite(other.lengthFt())
                        || other.widthFt() <= 0 || other.lengthFt() <= 0) {
                    continue;
                }
                boolean overlaps = room.xFt() < other.xFt() + other.widthFt() - EPSILON
                        && room.xFt() + room.widthFt() > other.xFt() + EPSILON
                        && room.yFt() < other.yFt() + other.lengthFt() - EPSILON
                        && room.yFt() + room.lengthFt() > other.yFt() + EPSILON;
                if (overlaps) {
                    String otherName = other.name() == null || other.name().isBlank() ? "another room" : other.name();
                    errors.add(roomName + " overlaps " + otherName + " on floor " + room.floor() + ".");
                }
            }
        }

        for (Map.Entry<String, Integer> requirement : expected.entrySet()) {
            int count = actual.getOrDefault(requirement.getKey(), 0);
            if (count != requirement.getValue()) {
                errors.add("Expected " + requirement.getValue() + " " + requestedNames.get(requirement.getKey())
                        + " space(s), but the model returned " + count + ".");
            }
        }
        return errors;
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
