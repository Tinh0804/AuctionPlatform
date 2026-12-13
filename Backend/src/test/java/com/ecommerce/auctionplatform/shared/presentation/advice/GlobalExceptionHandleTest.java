package com.ecommerce.auctionplatform.shared.presentation.advice;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.HttpMethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandleTest {
    private final GlobalExceptionHandle handler = new GlobalExceptionHandle();

    @Test
    void customBusinessCodeUsesAValidHttpStatus() {
        var response = handler.handleDomainException(new DomainException(AuctionDomainErrorCode.CANNOT_BID_OWN_AUCTION));

        assertEquals(400, response.getStatusCode().value());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("CANNOT_BID_OWN_AUCTION", response.getBody().getProperties().get("code"));
        assertEquals(1014, response.getBody().getProperties().get("business_code"));
    }

    @Test
    void accessDeniedExceptionReturnsForbidden() {
        var response = handler.handleAccessDeniedException(new AccessDeniedException("Access denied"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(403, response.getBody().getStatus());
        assertEquals("FORBIDDEN", response.getBody().getProperties().get("code"));
    }

    @Test
    void httpMessageNotReadableReturnsBadRequest() {
        var response = handler.handleHttpMessageNotReadable(new HttpMessageNotReadableException("Malformed JSON"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("MALFORMED_JSON", response.getBody().getProperties().get("code"));
    }

    @Test
    void httpRequestMethodNotSupportedReturnsMethodNotAllowed() {
        var response = handler.handleMethodNotSupported(new HttpRequestMethodNotSupportedException("POST"));

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals(405, response.getBody().getStatus());
        assertEquals("METHOD_NOT_ALLOWED", response.getBody().getProperties().get("code"));
    }

    @Test
    void noResourceFoundReturnsNotFound() {
        var response = handler.handleNoResourceFound(new NoResourceFoundException(HttpMethod.GET, "/unknown-path"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().getStatus());
        assertEquals("ENDPOINT_NOT_FOUND", response.getBody().getProperties().get("code"));
    }

    @Test
    void optimisticLockingFailureReturnsConflict409() {
        var response = handler.handleConcurrencyConflict(new OptimisticLockingFailureException("stale version"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("CONCURRENCY_CONFLICT", response.getBody().getProperties().get("code"));
    }

    @Test
    void dataIntegrityViolationReturnsConflict409() {
        var response = handler.handleDataIntegrityViolation(new DataIntegrityViolationException("duplicate key"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("DATA_CONFLICT", response.getBody().getProperties().get("code"));
    }
}
