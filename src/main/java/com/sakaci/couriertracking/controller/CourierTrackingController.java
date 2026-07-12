package com.sakaci.couriertracking.controller;

import org.springframework.web.bind.annotation.RestController;

import com.sakaci.couriertracking.domain.dto.CourierLocationDto;
import com.sakaci.couriertracking.domain.dto.StoreEntranceDto;
import com.sakaci.couriertracking.event.LocationUpdateEvent;
import com.sakaci.couriertracking.event.StoreEntranceEvent;
import com.sakaci.couriertracking.event.producer.LocationEventProducer;
import com.sakaci.couriertracking.event.producer.StoreEntranceEventProducer;
import com.sakaci.couriertracking.service.CourierLocationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;

import java.time.Instant;

import org.springframework.cache.CacheManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;



@RestController
@RequestMapping("/api/courier")
@RequiredArgsConstructor
@Tag(name = "Courier Tracking", description = "Courier location ingestion, distance queries, and cache operations")
public class CourierTrackingController {

    private final LocationEventProducer locationEventProducer;
    private final StoreEntranceEventProducer storeEntranceEventProducer;
    private final CourierLocationService courierLocationService;
    private final CacheManager cacheManager;

    @Operation(
            summary = "Get total travel distance",
            description = "Returns the total distance travelled by a courier in meters, calculated from persisted courier locations."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Total distance in meters",
                    content = @Content(schema = @Schema(implementation = Double.class)))
    })
    @GetMapping("/total-distance/{courierId}")
    public ResponseEntity<Double> getTotalTravelDistance(
            @Parameter(description = "Courier identifier", example = "courier-1")
            @PathVariable String courierId) {
        Double distance = courierLocationService.getTotalTravelDistance(courierId);
        return ResponseEntity.ok(distance);
    }
    
    @Operation(
            summary = "Get last segment distance",
            description = "Returns the distance in meters between the latest two recorded courier locations."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Last segment distance in meters",
                    content = @Content(schema = @Schema(implementation = Double.class)))
    })
    @GetMapping("/last-distance/{courierId}")
    public ResponseEntity<Double> getLastTravelDistance(
            @Parameter(description = "Courier identifier", example = "courier-1")
            @PathVariable String courierId) {
        Double distance = courierLocationService.getLastTravelDistance(courierId);
        return ResponseEntity.ok(distance);
    }

    @Operation(
            summary = "Record courier location",
            description = "Accepts a courier location update and publishes it to Kafka. Persistence and store entrance detection happen asynchronously."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Location update accepted for asynchronous processing",
                    content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = String.class)))
    })
    @PostMapping
    public ResponseEntity<Void> recordLocation(@RequestBody @Valid CourierLocationDto dto) {
        LocationUpdateEvent event = new LocationUpdateEvent(
                dto.getCourierId(),
                dto.getLat(),
                dto.getLng(),
                Instant.now()
            );
        locationEventProducer.sendLocationUpdate(event);
        return ResponseEntity.accepted().build();
    }

    @Operation(
            summary = "Publish store entrance event",
            description = "Publishes an auxiliary store entrance event to Kafka. The primary case flow detects store entrances from courier location updates."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Store entrance event accepted for asynchronous processing",
                    content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = String.class)))
    })
    @PostMapping("/store-entrance")
    public ResponseEntity<Void> recordStoreEntrance(@RequestBody @Valid StoreEntranceDto dto) {
        StoreEntranceEvent event = new StoreEntranceEvent(
                dto.getCourierId(),
                dto.getStoreId(),
                Instant.now()
            );
        storeEntranceEventProducer.sendStoreEntranceEvent(event);
        return ResponseEntity.accepted().build();
    }
    
    @Operation(
            summary = "Evict application caches",
            description = "Clears all caches known to the active Spring CacheManager. Currently clears the Caffeine stores cache."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Caches evicted",
                    content = @Content)
    })
    @PostMapping("/evict-cache")
    public ResponseEntity<Void> evictCache() {
        cacheManager.getCacheNames().forEach(cacheName -> cacheManager.getCache(cacheName).clear());
        return ResponseEntity.accepted().build();
    }
}
