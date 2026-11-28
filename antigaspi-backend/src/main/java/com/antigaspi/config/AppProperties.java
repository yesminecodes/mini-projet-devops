package com.antigaspi.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Cors cors,
        Storage storage,
        Cancellation cancellation,
        String timezone,
        boolean seedDemo,
        boolean commerceAutoValidation) {

    public record Jwt(String secret, Duration expiration) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Storage(String photosDir) {}

    public record Cancellation(int graceMinutes, int beforePickupMinutes) {}
}
