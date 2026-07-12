package com.sakaci.couriertracking.domain.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Store entrance event request")
public class StoreEntranceDto {
    @NotBlank(message = "Courier ID cannot be blank")
    @Schema(description = "Unique courier identifier", example = "courier-1", requiredMode = Schema.RequiredMode.REQUIRED)
    private String courierId;

    @NotNull(message = "Store ID cannot be null")
    @Schema(description = "Store identifier from the stores table", example = "123e4567-e89b-12d3-a456-426614174000", requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID storeId;
}
