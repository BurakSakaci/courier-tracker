package com.sakaci.couriertracking.event.producer;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.sakaci.couriertracking.config.CourierKafkaProperties;
import com.sakaci.couriertracking.event.LocationUpdateEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class LocationEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final CourierKafkaProperties kafkaProperties;

    public void sendLocationUpdate(LocationUpdateEvent event) {
        String topic = kafkaProperties.topics().locationUpdates();
        kafkaTemplate.send(topic, event.getCourierId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish location update. topic={}, key={}",
                                topic, event.getCourierId(), ex);
                    } else {
                        log.debug("Published location update. topic={}, partition={}, offset={}, key={}",
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset(),
                                event.getCourierId());
                    }
                });
    }
}
