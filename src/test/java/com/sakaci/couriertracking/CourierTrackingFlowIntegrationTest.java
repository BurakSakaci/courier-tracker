package com.sakaci.couriertracking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.sakaci.couriertracking.domain.entity.Store;
import com.sakaci.couriertracking.domain.repository.CourierLocationRepository;
import com.sakaci.couriertracking.domain.repository.StoreEntranceRepository;
import com.sakaci.couriertracking.domain.repository.StoreRepository;
import com.sakaci.couriertracking.event.LocationUpdateEvent;
import com.sakaci.couriertracking.event.consumer.LocationEventConsumer;
import com.sakaci.couriertracking.service.CourierLocationService;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Transactional
class CourierTrackingFlowIntegrationTest {

    @Autowired
    private LocationEventConsumer locationEventConsumer;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private StoreEntranceRepository storeEntranceRepository;

    @Autowired
    private CourierLocationRepository courierLocationRepository;

    @Autowired
    private CourierLocationService courierLocationService;

    @Test
    void locationUpdatesPersistLocationsDetectEntrancesSuppressReentryAndCalculateDistance() {
        Store store = storeRepository.findAll().stream()
                .filter(s -> s.getName().contains("Ataşehir"))
                .findFirst()
                .orElseThrow();
        String courierId = "integration-courier-" + UUID.randomUUID();
        Instant firstTimestamp = Instant.parse("2026-01-01T10:00:00Z");

        locationEventConsumer.processLocationUpdate(new LocationUpdateEvent(
                courierId,
                store.getLat(),
                store.getLng(),
                firstTimestamp
        ));

        assertEquals(1, courierLocationRepository.countByCourierId(courierId));
        assertEquals(1, storeEntranceRepository.countByCourierIdAndStoreId(courierId, store.getId()));

        locationEventConsumer.processLocationUpdate(new LocationUpdateEvent(
                courierId,
                store.getLat() + 0.0001,
                store.getLng(),
                firstTimestamp.plusSeconds(30)
        ));

        assertEquals(2, courierLocationRepository.countByCourierId(courierId));
        assertEquals(1, storeEntranceRepository.countByCourierIdAndStoreId(courierId, store.getId()));

        locationEventConsumer.processLocationUpdate(new LocationUpdateEvent(
                courierId,
                store.getLat() + 0.0002,
                store.getLng(),
                firstTimestamp.plusSeconds(61)
        ));

        assertEquals(3, courierLocationRepository.countByCourierId(courierId));
        assertEquals(2, storeEntranceRepository.countByCourierIdAndStoreId(courierId, store.getId()));
        assertTrue(courierLocationService.getTotalTravelDistance(courierId) > 0);
    }

    @Test
    void farLocationDoesNotCreateStoreEntrance() {
        Store store = storeRepository.findAll().stream()
                .filter(s -> s.getName().contains("Ataşehir"))
                .findFirst()
                .orElseThrow();
        String courierId = "far-courier-" + UUID.randomUUID();

        locationEventConsumer.processLocationUpdate(new LocationUpdateEvent(
                courierId,
                39.0,
                29.0,
                Instant.parse("2026-01-01T11:00:00Z")
        ));

        assertEquals(1, courierLocationRepository.countByCourierId(courierId));
        assertEquals(0, storeEntranceRepository.countByCourierIdAndStoreId(courierId, store.getId()));
        assertFalse(storeEntranceRepository.findTopByCourierIdAndStoreIdOrderByEntranceTimeDesc(
                courierId,
                store.getId()
        ).isPresent());
    }
}
