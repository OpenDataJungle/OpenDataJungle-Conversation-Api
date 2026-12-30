package com.opendatajungle.conversation.api.client.config;

import com.opendatajungle.commons.client.dto.GeneralResponseException;
import com.opendatajungle.conversation.api.business.exception.ReferenceDataUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ApplicationExceptionHandlerTest {

    private static final String REQUEST_PATH = "/api/v1/conversations";

    @Mock
    private HttpServletRequest request;

    private ApplicationExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ApplicationExceptionHandler();
        lenient().when(request.getRequestURI()).thenReturn(REQUEST_PATH);
    }

    @Test
    void handleReferenceDataUnavailableException_shouldReportTheOutageAsBadGateway_withoutLeakingTheUpstreamMessage() {
        // Given
        ReferenceDataUnavailableException ex = new ReferenceDataUnavailableException(new RuntimeException("boom"));

        // When
        ResponseEntity<GeneralResponseException> response = handler.handleReferenceDataUnavailableException(ex, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("REFERENCE_DATA_UNAVAILABLE");
        assertThat(response.getBody().path()).isEqualTo(REQUEST_PATH);
        assertThat(response.getBody().message())
                .isEqualTo("The reference-data service could not be reached")
                .doesNotContain("boom");
    }
}
