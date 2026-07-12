package com.sakaci.couriertracking.event.producer;

import com.sakaci.couriertracking.config.CourierKafkaProperties;
import com.sakaci.couriertracking.event.LocationUpdateEvent;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LocationEventProducerTest {
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;
    private LocationEventProducer producer;

    @BeforeEach
    void setUp() {
        producer = new LocationEventProducer(kafkaTemplate, new CourierKafkaProperties(
                new CourierKafkaProperties.Topics(
                        "test",
                        "store-entrance-events",
                        "location-update-topic.dlq",
                        "store-entrance-topic.dlq"
                ),
                3,
                (short) 1,
                3
        ));
    }

    @Test
    void sendLocationUpdate_sendsToKafka() {
        LocationUpdateEvent event = Instancio.create(LocationUpdateEvent.class);
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(new CompletableFuture<>());

        producer.sendLocationUpdate(event);

        verify(kafkaTemplate, times(1)).send(eq("test"), eq(event.getCourierId()), eq(event));
    }
}
