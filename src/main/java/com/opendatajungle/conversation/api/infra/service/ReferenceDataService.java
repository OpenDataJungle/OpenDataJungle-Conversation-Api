package com.opendatajungle.conversation.api.infra.service;

import com.opendatajungle.conversation.api.business.service.ReferenceDataUseCase;
import com.opendatajungle.conversation.api.infra.repository.ReferenceDataRepository;

import java.util.UUID;

public class ReferenceDataService implements ReferenceDataUseCase {
    private final ReferenceDataRepository referenceDataRepository;

    public ReferenceDataService(ReferenceDataRepository referenceDataRepository) {
        this.referenceDataRepository = referenceDataRepository;
    }

    @Override
    public UUID getCurrentUserId() {
        return referenceDataRepository.getCurrentUserId();
    }
}
