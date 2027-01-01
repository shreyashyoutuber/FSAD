package com.bharathome.database.dto;

import java.util.List;

public record PlannerLayoutResponse(List<RoomPlacement> rooms, List<String> notes) {
    public record RoomPlacement(
            String kind,
            String name,
            int floor,
            double xFt,
            double yFt,
            double widthFt,
            double lengthFt) {
    }
}
