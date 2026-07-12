package com.sakaci.couriertracking.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sakaci.couriertracking.service.DistanceCalculatorService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/distance-calculation")
@RequiredArgsConstructor
@Tag(name = "Distance Calculation", description = "Distance strategy discovery and runtime strategy switching")
public class DistanceCalculationController {
    
    private final DistanceCalculatorService calculatorService;
    
    @Operation(
            summary = "List distance strategies",
            description = "Returns registered distance calculation strategy bean names."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Available strategies",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = String.class))))
    })
    @GetMapping("/strategies")
    public ResponseEntity<List<String>> getAvailableStrategies() {
        return ResponseEntity.ok(calculatorService.getAvailableStrategies());
    }
    
    @Operation(
            summary = "Set active distance strategy",
            description = "Switches the active distance calculation strategy. Valid values are usually haversineStrategy and vincentyStrategy."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Strategy changed",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "400", description = "Unknown strategy",
                    content = @Content(schema = @Schema(implementation = String.class)))
    })
    @PostMapping("/strategy/{name}")
    public ResponseEntity<String> setActiveStrategy(
            @Parameter(description = "Strategy bean name", example = "haversineStrategy")
            @PathVariable String name) {
        try {
            calculatorService.setActiveStrategy(name);
            return ResponseEntity.ok("Strategy set to: " + name);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
