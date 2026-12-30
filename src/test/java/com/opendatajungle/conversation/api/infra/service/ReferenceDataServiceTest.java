package com.opendatajungle.conversation.api.infra.service;

import com.opendatajungle.conversation.api.infra.repository.ReferenceDataRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferenceDataServiceTest {

    @Mock
    private ReferenceDataRepository referenceDataRepository;

    @InjectMocks
    private ReferenceDataService service;

    @Test
    void getCurrentUserId_shouldNotMemoiseTheIdentity_betweenCalls() {
        // Given: two successive callers, served by the same singleton use case
        UUID aliceId = UUID.randomUUID();
        UUID bobId = UUID.randomUUID();
        when(referenceDataRepository.getCurrentUserId()).thenReturn(aliceId, bobId);

        // When
        UUID firstCaller = service.getCurrentUserId();
        UUID secondCaller = service.getCurrentUserId();

        // Then: the identity of the first caller is not served again to the second
        assertThat(firstCaller).isEqualTo(aliceId);
        assertThat(secondCaller).isEqualTo(bobId);
    }
}
