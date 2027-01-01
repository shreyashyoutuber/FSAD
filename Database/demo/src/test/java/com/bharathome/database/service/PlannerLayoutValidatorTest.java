package com.bharathome.database.service;

import com.bharathome.database.dto.PlannerGenerationRequest;
import com.bharathome.database.dto.PlannerLayoutResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlannerLayoutValidatorTest {
    private final PlannerLayoutValidator validator = new PlannerLayoutValidator();

    @Test
    void acceptsAContainedNonOverlappingLayoutWithRequestedCounts() {
        PlannerGenerationRequest request = request();
        PlannerLayoutResponse layout = new PlannerLayoutResponse(List.of(
                room("bedroom", "Bedroom 1", 1, 2, 2, 8, 10),
                room("kitchen", "Kitchen", 1, 10, 2, 6, 7)), List.of());

        assertThat(validator.validate(request, layout)).isEmpty();
    }

    @Test
    void rejectsRoomsOutsideSetbacksAndRoomsThatOverlapOnTheSameFloor() {
        PlannerGenerationRequest request = request();
        PlannerLayoutResponse layout = new PlannerLayoutResponse(List.of(
                room("bedroom", "Bedroom 1", 1, 0, 2, 9, 10),
                room("kitchen", "Kitchen", 1, 8, 5, 6, 7)), List.of());

        List<String> errors = validator.validate(request, layout);

        assertThat(errors).anyMatch(error -> error.contains("setback"));
        assertThat(errors).anyMatch(error -> error.contains("overlaps"));
    }

    @Test
    void rejectsMissingRoomCountsAndOutOfRangeFloors() {
        PlannerGenerationRequest request = request();
        PlannerLayoutResponse layout = new PlannerLayoutResponse(List.of(
                room("bedroom", "Bedroom 1", 3, 2, 2, 8, 10)), List.of());

        List<String> errors = validator.validate(request, layout);

        assertThat(errors).anyMatch(error -> error.contains("outside the requested range"));
        assertThat(errors).anyMatch(error -> error.contains("Expected 1 kitchen"));
    }

    private PlannerGenerationRequest request() {
        return new PlannerGenerationRequest(
                20.0, 30.0, 2.0, 2.0, 2.0, 2.0, 2,
                List.of(
                        new PlannerGenerationRequest.RoomRequirement("bedroom", 1),
                        new PlannerGenerationRequest.RoomRequirement("kitchen", 1)),
                "Modern", "", "North", "East", false);
    }

    private PlannerLayoutResponse.RoomPlacement room(
            String kind, String name, int floor, double x, double y, double width, double length) {
        return new PlannerLayoutResponse.RoomPlacement(kind, name, floor, x, y, width, length);
    }
}
