package com.spendsense.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void returns429WithRetryAfterHeaderForRateLimit() {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/ai/parse-expense");
        ResponseEntity<ProblemDetail> res = handler.handleApiException(
                ApiException.tooManyRequests("AI limit reached", 42), req);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(res.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("42");
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().getDetail()).isEqualTo("AI limit reached");
    }

    @Test
    void returns422UnprocessableContentForParseFailure() {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/ai/parse-expense");
        ResponseEntity<ProblemDetail> res = handler.handleApiException(
                ApiException.unprocessable("Couldn't understand"), req);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void hidesInternalExceptionDetails() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/expenses");
        ProblemDetail problem = handler.handleUnexpected(new RuntimeException("secret SQL password"), req);

        assertThat(problem.getStatus()).isEqualTo(500);
        assertThat(problem.getDetail()).doesNotContain("secret SQL password");
        assertThat(problem.getProperties()).containsKey(CorrelationIdFilter.MDC_TRACE_ID_KEY);
    }
}
