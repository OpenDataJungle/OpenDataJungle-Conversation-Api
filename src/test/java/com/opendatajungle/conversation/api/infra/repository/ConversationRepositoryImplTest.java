package com.opendatajungle.conversation.api.infra.repository;

import com.opendatajungle.conversation.api.business.model.Conversation;
import com.opendatajungle.conversation.api.infra.entity.ConversationEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationRepositoryImplTest {

    private final UUID conversationId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final Instant createdAt = Instant.parse("2024-01-01T10:00:00Z");
    private final Instant lastMessageAt = Instant.parse("2024-01-02T10:00:00Z");
    @Mock
    private ConversationJpaRepository conversationJpaRepository;
    @InjectMocks
    private ConversationRepositoryImpl conversationRepositoryImpl;

    private Conversation buildConversation() {
        return new Conversation(conversationId, userId, "title", "system message", createdAt, lastMessageAt);
    }

    private ConversationEntity buildEntity() {
        ConversationEntity entity = new ConversationEntity();
        entity.setId(conversationId);
        entity.setUserId(userId);
        entity.setTitle("title");
        entity.setSystemMessage("system message");
        entity.setCreatedAt(createdAt);
        entity.setLastMessageAt(lastMessageAt);
        return entity;
    }

    @Test
    void save_shouldPersistEntityAndReturnMappedConversation() {
        // Given
        Conversation conversation = buildConversation();
        when(conversationJpaRepository.save(any(ConversationEntity.class))).thenReturn(buildEntity());

        // When
        Conversation saved = conversationRepositoryImpl.save(conversation);

        // Then
        ArgumentCaptor<ConversationEntity> captor = ArgumentCaptor.forClass(ConversationEntity.class);
        verify(conversationJpaRepository).save(captor.capture());
        ConversationEntity persistedEntity = captor.getValue();
        assertThat(persistedEntity.getId()).isEqualTo(conversationId);
        assertThat(persistedEntity.getUserId()).isEqualTo(userId);
        assertThat(persistedEntity.getTitle()).isEqualTo("title");
        assertThat(persistedEntity.getSystemMessage()).isEqualTo("system message");
        assertThat(persistedEntity.getCreatedAt()).isEqualTo(createdAt);
        assertThat(persistedEntity.getLastMessageAt()).isEqualTo(lastMessageAt);

        assertThat(saved.getId()).isEqualTo(conversationId);
        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getTitle()).isEqualTo("title");
        assertThat(saved.getSystemMessage()).isEqualTo("system message");
        assertThat(saved.getCreatedAt()).isEqualTo(createdAt);
        assertThat(saved.getLastMessageAt()).isEqualTo(lastMessageAt);
    }

    @Test
    void updateLastMessageAtToNow_shouldUpdateOnlyLastMessageAtColumn() {
        // Given
        Conversation conversation = buildConversation();

        // When
        conversationRepositoryImpl.updateLastMessageAtToNow(conversation);

        // Then
        ArgumentCaptor<Instant> captor = ArgumentCaptor.forClass(Instant.class);
        verify(conversationJpaRepository).updateLastMessageAt(eq(conversationId), captor.capture());
        assertThat(conversation.getLastMessageAt()).isEqualTo(captor.getValue());
    }

    @Test
    void findByIdAndUserId_shouldReturnMappedConversation_whenFound() {
        // Given
        when(conversationJpaRepository.findByIdAndUserId(conversationId, userId)).thenReturn(Optional.of(buildEntity()));

        // When
        Optional<Conversation> result = conversationRepositoryImpl.findByIdAndUserId(conversationId, userId);

        // Then
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(conversationId);
    }

    @Test
    void findByIdAndUserId_shouldReturnEmpty_whenNotFound() {
        // Given
        when(conversationJpaRepository.findByIdAndUserId(conversationId, userId)).thenReturn(Optional.empty());

        // When
        Optional<Conversation> result = conversationRepositoryImpl.findByIdAndUserId(conversationId, userId);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void findAllByUserId_shouldReturnMappedConversations() {
        // Given
        when(conversationJpaRepository.findAllByUserId(userId)).thenReturn(List.of(buildEntity()));

        // When
        List<Conversation> result = conversationRepositoryImpl.findAllByUserId(userId);

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getId()).isEqualTo(conversationId);
    }

    @Test
    void findAll_shouldReturnMappedConversations() {
        // Given
        when(conversationJpaRepository.findAll()).thenReturn(List.of(buildEntity()));

        // When
        List<Conversation> result = conversationRepositoryImpl.findAll();

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getId()).isEqualTo(conversationId);
    }

    @Test
    void delete_shouldDelegateToJpaRepository() {
        // Given
        List<UUID> ids = List.of(conversationId);

        // When
        conversationRepositoryImpl.delete(ids);

        // Then
        verify(conversationJpaRepository).deleteAllById(ids);
    }
}
