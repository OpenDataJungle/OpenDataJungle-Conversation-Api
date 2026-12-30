package com.opendatajungle.conversation.api.infra.repository;

import com.opendatajungle.commons.util.DateUtils;
import com.opendatajungle.conversation.api.business.model.Conversation;
import com.opendatajungle.conversation.api.business.repository.ConversationRepository;
import com.opendatajungle.conversation.api.infra.entity.ConversationEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
public class ConversationRepositoryImpl implements ConversationRepository {
    private final ConversationJpaRepository conversationJpaRepository;

    @Override
    public Conversation save(Conversation conversation) {
        ConversationEntity entity = toConversationEntity(conversation);
        return toConversation(conversationJpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void updateLastMessageAtToNow(Conversation conversation) {
        Instant now = DateUtils.now();
        conversationJpaRepository.updateLastMessageAt(conversation.getId(), now);
        conversation.setLastMessageAt(now);
    }

    @Override
    public Optional<Conversation> findByIdAndUserId(UUID conversationId, UUID userId) {
        return conversationJpaRepository.findByIdAndUserId(conversationId, userId).map(this::toConversation);
    }

    @Override
    public List<Conversation> findAllByUserId(UUID userId) {
        return conversationJpaRepository.findAllByUserId(userId).stream()
                .map(this::toConversation)
                .toList();
    }

    @Override
    public List<Conversation> findAll() {
        return conversationJpaRepository.findAll().stream()
                .map(this::toConversation)
                .toList();
    }

    @Override
    public void delete(List<UUID> conversationIdsToDelete) {
        conversationJpaRepository.deleteAllById(conversationIdsToDelete);
    }

    private ConversationEntity toConversationEntity(Conversation conversation) {
        ConversationEntity conversationEntity = new ConversationEntity();
        conversationEntity.setId(conversation.getId());
        conversationEntity.setUserId(conversation.getUserId());
        conversationEntity.setTitle(conversation.getTitle());
        conversationEntity.setSystemMessage(conversation.getSystemMessage());
        conversationEntity.setCreatedAt(conversation.getCreatedAt());
        conversationEntity.setLastMessageAt(conversation.getLastMessageAt());
        return conversationEntity;
    }

    private Conversation toConversation(ConversationEntity entity) {
        return new Conversation(
                entity.getId(),
                entity.getUserId(),
                entity.getTitle(),
                entity.getSystemMessage(),
                entity.getCreatedAt(),
                entity.getLastMessageAt()
        );
    }
}
