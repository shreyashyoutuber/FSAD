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
                room("custom", "Family lounge", 1, 2, 2, 8, 10),
                room("custom", "Music studio", 1, 10, 2, 6, 7),
                room("custom", "Music studio", 2, 10, 2, 6, 7)), List.of());

        assertThat(validator.validate(request, layout)).isEmpty();
    }

    @Test
    void rejectsRoomsOutsideSetbacksAndRoomsThatOverlapOnTheSameFloor() {
        PlannerGenerationRequest request = request();
        PlannerLayoutResponse layout = new PlannerLayoutResponse(List.of(
                room("custom", "Family lounge", 1, 0, 2, 9, 10),
                room("custom", "Music studio", 1, 8, 5, 6, 7)), List.of());

        List<String> errors = validator.validate(request, layout);

        assertThat(errors).anyMatch(error -> error.contains("setback"));
        assertThat(errors).anyMatch(error -> error.contains("overlaps"));
    }

    @Test
    void rejectsMissingRoomCountsAndOutOfRangeFloors() {
        PlannerGenerationRequest request = request();
        PlannerLayoutResponse layout = new PlannerLayoutResponse(List.of(
                room("custom", "Family lounge", 3, 2, 2, 8, 10)), List.of());

        List<String> errors = validator.validate(request, layout);

        assertThat(errors).anyMatch(error -> error.contains("outside the requested range"));
        assertThat(errors).anyMatch(error -> error.toLowerCase().contains("expected 2 music studio"));
    }

    @Test
    void rejectsSpacesNotRequestedByTheUser() {
        PlannerLayoutResponse layout = new PlannerLayoutResponse(List.of(
                room("custom", "Family lounge", 1, 2, 2, 8, 10),
                room("custom", "Music studio", 1, 10, 2, 6, 7),
                room("custom", "Unrequested room", 2, 2, 15, 6, 6)), List.of());

        assertThat(validator.validate(request(), layout))
                .anyMatch(error -> error.contains("unrequested space"));
    }

    private PlannerGenerationRequest request() {
        return new PlannerGenerationRequest(
                20.0, 30.0, 2.0, 2.0, 2.0, 2.0, 2,
                List.of(
                        new PlannerGenerationRequest.RoomRequirement("Family lounge", 1),
                        new PlannerGenerationRequest.RoomRequirement("Music studio", 2)),
                "Modern", "", "North", "East", false);
    }

    private PlannerLayoutResponse.RoomPlacement room(
            String kind, String name, int floor, double x, double y, double width, double length) {
        return new PlannerLayoutResponse.RoomPlacement(kind, name, floor, x, y, width, length);
    }
}
