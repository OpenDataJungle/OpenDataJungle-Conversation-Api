package com.opendatajungle.conversation.api.client.config;

import com.opendatajungle.commons.client.dto.GeneralResponseException;
import com.opendatajungle.conversation.api.business.exception.ReferenceDataUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApplicationExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(ApplicationExceptionHandler.class);

    @ExceptionHandler(ReferenceDataUnavailableException.class)
    public ResponseEntity<GeneralResponseException> handleReferenceDataUnavailableException(ReferenceDataUnavailableException ex, HttpServletRequest request) {
        logger.error("ReferenceDataUnavailableException: path={}, message={}", request.getRequestURI(), ex.getMessage(), ex);
        GeneralResponseException response = new GeneralResponseException(
                "REFERENCE_DATA_UNAVAILABLE",
                "The reference-data service could not be reached",
                request.getRequestURI(),
                null,
                null
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);
    }
}
