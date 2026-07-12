package com.sakaci.couriertracking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.kafka")
public record CourierKafkaProperties(
        Topics topics,
        int partitions,
        short replicationFactor,
        int listenerConcurrency
) {
    public record Topics(
            String locationUpdates,
            String storeEntrances,
            String locationUpdatesDlq,
            String storeEntrancesDlq
    ) {
    }
}
