package com.bharathome.database.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PlannerGenerationRequest(
        @NotNull @DecimalMin("1.0") @DecimalMax("500.0") Double plotWidthFt,
        @NotNull @DecimalMin("1.0") @DecimalMax("500.0") Double plotLengthFt,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double frontSetbackFt,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double rearSetbackFt,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double leftSetbackFt,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double rightSetbackFt,
        @Min(1) @Max(4) int floors,
        @NotEmpty @Size(max = 20) List<@Valid RoomRequirement> rooms,
        @Size(max = 60) String style,
        @Size(max = 1000) String specialRequirements,
        @Size(max = 10) String roadDirection,
        @Size(max = 10) String entranceDirection,
        boolean vastu) {

    public record RoomRequirement(
            @NotBlank @Size(max = 30) String kind,
            @Min(0) @Max(12) int count) {
    }
}
