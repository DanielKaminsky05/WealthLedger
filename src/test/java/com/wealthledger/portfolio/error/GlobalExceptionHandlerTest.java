package com.wealthledger.portfolio.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Pure unit tests (no Spring context) that call {@link GlobalExceptionHandler} methods
 * directly and assert the mapped HTTP status and {@link ApiError} code.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private MockHttpServletRequest request(String uri) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRequestURI(uri);
        return req;
    }

    @Test
    void handleNotFoundMapsTo404() {
        ResponseEntity<ApiError> response =
                handler.handleNotFound(new NotFoundException("x"), request("/advisors/999"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("x", response.getBody().message());
        assertEquals("/advisors/999", response.getBody().path());
    }

    @Test
    void handleBusinessRuleMapsTo422WithCustomCode() {
        ResponseEntity<ApiError> response = handler.handleBusinessRule(
                new BusinessRuleException("INSUFFICIENT_CASH", "msg"), request("/accounts/1/trades"));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INSUFFICIENT_CASH", response.getBody().code());
        assertEquals("msg", response.getBody().message());
    }

    @Test
    void handleForbiddenMapsTo403() {
        ResponseEntity<ApiError> response =
                handler.handleForbidden(new ForbiddenException("nope"), request("/accounts/8"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("FORBIDDEN", response.getBody().code());
    }

    @Test
    void handleConflictMapsTo409() {
        ResponseEntity<ApiError> response =
                handler.handleConflict(new ConflictException("dup"), request("/advisors"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("CONFLICT", response.getBody().code());
        assertEquals("dup", response.getBody().message());
    }
}
