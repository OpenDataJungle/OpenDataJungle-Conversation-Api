package com.opendatajungle.conversation.api.business.repository;

import com.opendatajungle.conversation.api.business.model.Conversation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository {
    Conversation save(Conversation conversation);

    void updateLastMessageAtToNow(Conversation conversation);

    Optional<Conversation> findByIdAndUserId(UUID conversationId, UUID userId);

    List<Conversation> findAllByUserId(UUID userId);

    List<Conversation> findAll();

    void delete(List<UUID> conversationIdsToDelete);
}
