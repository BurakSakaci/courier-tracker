package com.sakaci.couriertracking.service.impl;

import com.sakaci.couriertracking.strategy.HaversineStrategy;
import com.sakaci.couriertracking.strategy.VincentyStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MockitoExtension.class)
class DistanceCalculatorServiceImplTest {
    private DistanceCalculatorServiceImpl distanceCalculatorService;

    @BeforeEach
    void setUp() {
        distanceCalculatorService = new DistanceCalculatorServiceImpl(Map.of(
                "haversineStrategy", new HaversineStrategy(),
                "vincentyStrategy", new VincentyStrategy()
        ));
    }

    @Test
    void calculateDistance_usesActiveStrategy() {
        double d = distanceCalculatorService.calculateDistance(10, 20, 30, 40);
        assertTrue(d > 0);
    }

    @Test
    void getAvailableStrategies_containsExpected() {
        List<String> strategies = distanceCalculatorService.getAvailableStrategies();
        assertTrue(strategies.contains("haversineStrategy"));
        assertTrue(strategies.contains("vincentyStrategy"));
    }

    @Test
    void setActiveStrategy_switchesStrategy() {
        DistanceCalculatorServiceImpl service = new DistanceCalculatorServiceImpl(Map.of(
                "haversineStrategy", (lat1, lon1, lat2, lon2) -> 1.0,
                "vincentyStrategy", (lat1, lon1, lat2, lon2) -> 2.0
        ));

        service.setActiveStrategy("vincentyStrategy");

        assertEquals(2.0, service.calculateDistance(10, 20, 30, 40));
    }

    @Test
    void setActiveStrategy_unknown_throws() {
        assertThrows(IllegalArgumentException.class, () ->
            distanceCalculatorService.setActiveStrategy("unknownStrategy"));
    }
}
