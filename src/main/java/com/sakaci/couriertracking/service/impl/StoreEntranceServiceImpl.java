package com.sakaci.couriertracking.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sakaci.couriertracking.config.CourierTrackingProperties;
import com.sakaci.couriertracking.domain.entity.Store;
import com.sakaci.couriertracking.domain.entity.StoreEntrance;
import com.sakaci.couriertracking.domain.repository.StoreEntranceRepository;
import com.sakaci.couriertracking.service.StoreEntranceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class StoreEntranceServiceImpl implements StoreEntranceService {
    
    private final StoreEntranceRepository entranceRepository;
    private final CourierTrackingProperties properties;

    @Transactional
    @Override
    public void processPotentialEntrance(String courierId, Store store, 
                                       double distance, Instant timestamp) {
        Optional<StoreEntrance> lastEntrance = entranceRepository
            .findTopByCourierIdAndStoreIdOrderByEntranceTimeDesc(courierId, store.getId());
            
        if (lastEntrance.isEmpty() || 
            isOutsideReentryWindow(lastEntrance.get(), timestamp)) {
            
            StoreEntrance entrance = new StoreEntrance();
            entrance.setCourierId(courierId);
            entrance.setStoreId(store.getId());
            entrance.setEntranceTime(timestamp);
            
            entranceRepository.save(entrance);
        }
    }

    private boolean isOutsideReentryWindow(StoreEntrance lastEntrance, Instant newTimestamp) {
        Instant lastTime = lastEntrance.getEntranceTime();
        return Duration.between(lastTime, newTimestamp).toMinutes() >= properties.reentryMinutesThreshold();
    }
}
