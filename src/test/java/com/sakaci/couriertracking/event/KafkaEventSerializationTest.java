package com.sakaci.couriertracking.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.UUID;

import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

class KafkaEventSerializationTest {

    @Test
    void locationUpdateEventSerializesAndDeserializes() {
        LocationUpdateEvent event = new LocationUpdateEvent(
                "courier-1",
                40.9923307,
                29.1244229,
                Instant.parse("2026-01-01T10:00:00Z")
        );

        LocationUpdateEvent result = roundTrip(event, LocationUpdateEvent.class);

        assertEquals(event, result);
    }

    @Test
    void storeEntranceEventSerializesAndDeserializes() {
        StoreEntranceEvent event = new StoreEntranceEvent(
                "courier-1",
                UUID.randomUUID(),
                Instant.parse("2026-01-01T10:01:00Z")
        );

        StoreEntranceEvent result = roundTrip(event, StoreEntranceEvent.class);

        assertEquals(event, result);
    }

    private <T> T roundTrip(T event, Class<T> type) {
        Headers headers = new RecordHeaders();
        JsonSerializer<T> serializer = new JsonSerializer<>();
        JsonDeserializer<T> deserializer = new JsonDeserializer<>(type, false);
        deserializer.addTrustedPackages("com.sakaci.couriertracking.event");

        byte[] serialized = serializer.serialize("test-topic", headers, event);
        return deserializer.deserialize("test-topic", headers, serialized);
    }
}
