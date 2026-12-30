package com.opendatajungle.conversation.api.infra.service;

import java.util.UUID;
import java.util.function.Supplier;

public class CurrentUserIdCache {
    private UUID userId;

    public UUID get(Supplier<UUID> resolver) {
        if (userId == null) {
            userId = resolver.get();
        }
        return userId;
    }
}
