package com.opendatajungle.conversation.api.infra.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "open-data-jungle.reference-data-api")
public record OpenDataJungleReferenceDataApiProperties(
        String baseUrl,
        String userMe) {
}
