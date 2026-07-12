package com.sakaci.couriertracking.domain.dto;

import org.hibernate.validator.constraints.Range;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Courier location update request")
public class CourierLocationDto {
    @NotBlank(message = "Courier ID cannot be blank")
    @Schema(description = "Unique courier identifier", example = "courier-1", requiredMode = Schema.RequiredMode.REQUIRED)
    private String courierId;

    @NotNull(message = "Latitude cannot be null")
    @Range(min = -90, max = 90, message = "Latitude must be between -90 and 90")
    @Schema(description = "Courier latitude", example = "40.9923307", minimum = "-90", maximum = "90", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double lat;

    @NotNull(message = "Longitude cannot be null")
    @Range(min = -180, max = 180, message = "Longitude must be between -180 and 180")
    @Schema(description = "Courier longitude", example = "29.1244229", minimum = "-180", maximum = "180", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double lng;
}
