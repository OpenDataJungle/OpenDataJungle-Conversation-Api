package com.opendatajungle.conversation.api.infra.repository;

import com.opendatajungle.commons.business.exception.AccessDeniedException;
import com.opendatajungle.commons.business.service.AuthenticationUseCase;
import com.opendatajungle.conversation.api.business.exception.ReferenceDataUnavailableException;
import com.opendatajungle.conversation.api.infra.dto.UserResponse;
import com.opendatajungle.conversation.api.infra.properties.OpenDataJungleReferenceDataApiProperties;
import com.opendatajungle.conversation.api.infra.service.CurrentUserIdCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Slf4j
public class ReferenceDataRepository {
    public static final String AUTHORIZATION = "Authorization";
    public static final String BEARER = "Bearer ";
    private final RestClient restClient;
    private final OpenDataJungleReferenceDataApiProperties openDataJungleReferenceDataApiProperties;
    private final AuthenticationUseCase authenticationUseCase;
    private final CurrentUserIdCache currentUserIdCache;

    public ReferenceDataRepository(RestClient.Builder restClientBuilder, OpenDataJungleReferenceDataApiProperties openDataJungleReferenceDataApiProperties, AuthenticationUseCase authenticationUseCase, CurrentUserIdCache currentUserIdCache) {
        this.restClient = restClientBuilder.baseUrl(openDataJungleReferenceDataApiProperties.baseUrl()).build();
        this.openDataJungleReferenceDataApiProperties = openDataJungleReferenceDataApiProperties;
        this.authenticationUseCase = authenticationUseCase;
        this.currentUserIdCache = currentUserIdCache;
    }

    public UUID getCurrentUserId() {
        return currentUserIdCache.get(this::fetchCurrentUserId);
    }

    private UUID fetchCurrentUserId() {
        UserResponse userResponse;
        try {
            String bearerToken = authenticationUseCase.getToken().orElse("");

            userResponse = restClient.post()
                    .uri(this.openDataJungleReferenceDataApiProperties.userMe())
                    .header(AUTHORIZATION, BEARER + bearerToken)
                    .retrieve()
                    .body(UserResponse.class);
        } catch (HttpClientErrorException e) {
            log.error("Reference-data rejected the current user lookup: {}", e.getMessage(), e);
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED || e.getStatusCode() == HttpStatus.FORBIDDEN) {
                throw new AccessDeniedException("Access denied");
            }
            throw new ReferenceDataUnavailableException(e);
        } catch (Exception e) {
            log.error("Error while getting current user ID: {}", e.getMessage(), e);
            throw new ReferenceDataUnavailableException(e);
        }

        if (userResponse == null || userResponse.getId() == null) {
            log.error("Reference-data returned no identity for the current user");
            throw new AccessDeniedException("Access denied");
        }
        return userResponse.getId();
    }
}
