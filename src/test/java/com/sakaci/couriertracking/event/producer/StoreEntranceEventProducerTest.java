package com.sakaci.couriertracking.event.producer;

import com.sakaci.couriertracking.config.CourierKafkaProperties;
import com.sakaci.couriertracking.event.StoreEntranceEvent;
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
class StoreEntranceEventProducerTest {
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;
    private StoreEntranceEventProducer producer;

    @BeforeEach
    void setUp() {
        producer = new StoreEntranceEventProducer(kafkaTemplate, new CourierKafkaProperties(
                new CourierKafkaProperties.Topics(
                        "courier-locations",
                        "test",
                        "location-update-topic.dlq",
                        "store-entrance-topic.dlq"
                ),
                3,
                (short) 1,
                3
        ));
    }

    @Test
    void sendStoreEntranceEvent_sendsToKafka() {
        StoreEntranceEvent event = Instancio.create(StoreEntranceEvent.class);
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(new CompletableFuture<>());

        producer.sendStoreEntranceEvent(event);

        verify(kafkaTemplate, times(1)).send(eq("test"), eq(event.getCourierId()), eq(event));
    }
}
