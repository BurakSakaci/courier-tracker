package com.sakaci.couriertracking.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.stereotype.Service;

import com.sakaci.couriertracking.service.DistanceCalculatorService;
import com.sakaci.couriertracking.strategy.DistanceCalculationStrategy;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class DistanceCalculatorServiceImpl implements DistanceCalculatorService {
    private final Map<String, DistanceCalculationStrategy> strategies = new ConcurrentHashMap<>();
    private final AtomicReference<String> activeStrategy = new AtomicReference<>("haversineStrategy");

    public DistanceCalculatorServiceImpl(Map<String, DistanceCalculationStrategy> strategies) {
        this.strategies.putAll(strategies);
    }

    @Override
    public double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        String strategyName = activeStrategy.get();
        log.info("Calculating distance using strategy: {}", strategyName);
        DistanceCalculationStrategy strategy = strategies.get(strategyName);
        if (strategy == null) {
            throw new IllegalStateException("Active distance strategy is not registered: " + strategyName);
        }
        return strategy
               .calculateDistance(lat1, lng1, lat2, lng2);
    }
    
    @Override
    public List<String> getAvailableStrategies() {
        return new ArrayList<>(strategies.keySet());
    }

    @Override
    public void setActiveStrategy(String strategyName) {
        if (strategies.containsKey(strategyName)) {
            activeStrategy.set(strategyName);
        } else {
            throw new IllegalArgumentException("Unknown strategy: " + strategyName);
        }
    }
}
