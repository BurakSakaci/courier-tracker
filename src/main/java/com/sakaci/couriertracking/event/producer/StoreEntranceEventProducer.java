package com.sakaci.couriertracking.event.producer;


import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.sakaci.couriertracking.config.CourierKafkaProperties;
import com.sakaci.couriertracking.event.StoreEntranceEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class StoreEntranceEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final CourierKafkaProperties kafkaProperties;

    public void sendStoreEntranceEvent(StoreEntranceEvent event) {
        String topic = kafkaProperties.topics().storeEntrances();
        kafkaTemplate.send(topic, event.getCourierId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish store entrance event. topic={}, key={}, storeId={}",
                                topic, event.getCourierId(), event.getStoreId(), ex);
                    } else {
                        log.debug("Published store entrance event. topic={}, partition={}, offset={}, key={}, storeId={}",
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset(),
                                event.getCourierId(),
                                event.getStoreId());
                    }
                });
    }
}
