package com.opendatajungle.conversation.api.infra.repository;

import com.opendatajungle.commons.business.exception.AccessDeniedException;
import com.opendatajungle.commons.business.service.AuthenticationUseCase;
import com.opendatajungle.conversation.api.business.exception.ReferenceDataUnavailableException;
import com.opendatajungle.conversation.api.infra.dto.UserResponse;
import com.opendatajungle.conversation.api.infra.properties.OpenDataJungleReferenceDataApiProperties;
import com.opendatajungle.conversation.api.infra.service.CurrentUserIdCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReferenceDataRepositoryTest {

    @Mock
    private RestClient.Builder restClientBuilder;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestBodyUriSpec bodyUriSpec;

    @Mock
    private RestClient.RequestBodySpec bodySpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    @Mock
    private AuthenticationUseCase authenticationUseCase;

    private ReferenceDataRepository repository;

    @BeforeEach
    void setUp() {
        OpenDataJungleReferenceDataApiProperties properties =
                new OpenDataJungleReferenceDataApiProperties("http://localhost:8083/api/v1", "/users/me");

        when(restClientBuilder.baseUrl("http://localhost:8083/api/v1")).thenReturn(restClientBuilder);
        when(restClientBuilder.build()).thenReturn(restClient);

        // ReferenceDataRepository's constructor calls restClientBuilder.baseUrl(...).build() directly,
        // so it must be built after the builder stubs above are in place (@InjectMocks would run too early).
        repository = new ReferenceDataRepository(restClientBuilder, properties, authenticationUseCase, new CurrentUserIdCache());

        // getCurrentUserId() resolves the caller's own user via POST /users/me (bearer token identity)
        when(restClient.post()).thenReturn(bodyUriSpec);
        when(bodyUriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.header(anyString(), anyString())).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);

        when(authenticationUseCase.getToken()).thenReturn(Optional.of("bearer-token"));
    }

    @Test
    void getCurrentUserId_shouldReturnResolvedUserId_whenTheServiceAnswers() {
        // Given
        UUID userId = UUID.randomUUID();
        stubUserLookup(userId);

        // When
        UUID result = repository.getCurrentUserId();

        // Then: the caller is identified by POST /users/me, carrying its own bearer token
        assertThat(result).isEqualTo(userId);
        verify(bodyUriSpec).uri("/users/me");
        verify(bodySpec).header("Authorization", "Bearer bearer-token");
    }

    @Test
    void getCurrentUserId_shouldThrowAccessDenied_whenTheServiceRefusesTheCaller() {
        // Given: a rejected token is an authorization failure, not an upstream outage
        when(responseSpec.body(UserResponse.class))
                .thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, null, null));

        // When & Then
        assertThatThrownBy(() -> repository.getCurrentUserId())
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Access denied");
    }

    @Test
    void getCurrentUserId_shouldThrowAccessDenied_whenTheServiceForbidsTheCaller() {
        // Given: 403 is as much an authorization failure as 401
        when(responseSpec.body(UserResponse.class))
                .thenThrow(HttpClientErrorException.create(HttpStatus.FORBIDDEN, "Forbidden", HttpHeaders.EMPTY, null, null));

        // When & Then
        assertThatThrownBy(() -> repository.getCurrentUserId())
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Access denied");
    }

    @Test
    void getCurrentUserId_shouldThrowReferenceDataUnavailable_whenTheServiceAnswersWithAnUnexpectedClientError() {
        // Given: a 404/405 means the user-me endpoint is misconfigured, not that the caller is unauthorized
        when(responseSpec.body(UserResponse.class))
                .thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, null, null));

        // When & Then
        assertThatThrownBy(() -> repository.getCurrentUserId())
                .isInstanceOf(ReferenceDataUnavailableException.class);
    }

    @Test
    void getCurrentUserId_shouldThrowReferenceDataUnavailable_whenTheConnectionFails() {
        // Given: a transport failure (DNS, refused connection, timeout) must not look like an authorization refusal
        when(responseSpec.body(UserResponse.class)).thenThrow(new ResourceAccessException("connection refused"));

        // When & Then
        assertThatThrownBy(() -> repository.getCurrentUserId())
                .isInstanceOf(ReferenceDataUnavailableException.class);
    }

    @Test
    void getCurrentUserId_shouldThrowReferenceDataUnavailable_whenTheServiceAnswersWithAServerError() {
        // Given: a 5xx from reference-data is its own failure, not the caller's authorization being refused
        when(responseSpec.body(UserResponse.class))
                .thenThrow(HttpServerErrorException.create(HttpStatus.SERVICE_UNAVAILABLE, "Service Unavailable", HttpHeaders.EMPTY, null, null));

        // When & Then
        assertThatThrownBy(() -> repository.getCurrentUserId())
                .isInstanceOf(ReferenceDataUnavailableException.class);
    }

    @Test
    void getCurrentUserId_shouldThrowAccessDenied_whenUserLookupReturnsNoUser() {
        // Given
        when(responseSpec.body(UserResponse.class)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> repository.getCurrentUserId())
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getCurrentUserId_shouldThrowAccessDenied_whenTheServiceAnswersWithoutAnIdentity() {
        // Given: an answer carrying no id identifies nobody, so it cannot be trusted as a caller
        when(responseSpec.body(UserResponse.class)).thenReturn(new UserResponse());

        // When & Then
        assertThatThrownBy(() -> repository.getCurrentUserId())
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getCurrentUserId_shouldResolveTheCallerOnce_andReuseThatIdentityWithinOneCacheInstance() {
        // Given
        UUID aliceId = UUID.randomUUID();
        UUID bobId = UUID.randomUUID();
        stubUserLookup(aliceId);

        // Pre-Checks: the first call does reach the service and yields that identity
        assertThat(repository.getCurrentUserId()).isEqualTo(aliceId);
        verify(restClient, times(1)).post();

        // When: the service would now answer with somebody else
        stubUserLookup(bobId);
        UUID resolvedAgain = repository.getCurrentUserId();
        UUID resolvedAgain2 = repository.getCurrentUserId();

        // Then: the identity already resolved is reused, the service is not asked again
        assertThat(resolvedAgain).isEqualTo(aliceId);
        assertThat(resolvedAgain2).isEqualTo(aliceId);
        verify(restClient, times(1)).post();
    }

    private void stubUserLookup(UUID userId) {
        UserResponse userResponse = new UserResponse();
        userResponse.setId(userId);
        when(responseSpec.body(UserResponse.class)).thenReturn(userResponse);
    }
}
