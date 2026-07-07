package com.sakaci.couriertracking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record CourierTrackingProperties(
        double proximityThresholdMeters,
        long reentryMinutesThreshold
) {
}
