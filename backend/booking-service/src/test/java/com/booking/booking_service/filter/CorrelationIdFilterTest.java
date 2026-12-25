package com.booking.booking_service.filter;

import com.common.common_module.utility.Constants;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CorrelationIdFilterTest {

    @AfterEach
    void cleanup() {
        MDC.clear();
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldExposeTraceHeadersAndPreserveTraceMdcAfterRequest() throws Exception {
        Tracer tracer = mock(Tracer.class);
        Span span = mock(Span.class);
        TraceContext context = mock(TraceContext.class);

        when(tracer.currentSpan()).thenReturn(span);
        when(span.context()).thenReturn(context);
        when(context.traceId()).thenReturn("0af7651916cd43dd8448eb211c80319c");
        when(context.spanId()).thenReturn("b7ad6b7169203331");

        ObjectProvider<Tracer> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(tracer);

        // Simulate outer ServerHttpObservationFilter having populated traceId/spanId in MDC
        MDC.put(Constants.MDC_TRACE_ID, "0af7651916cd43dd8448eb211c80319c");
        MDC.put(Constants.MDC_SPAN_ID, "b7ad6b7169203331");

        CorrelationIdFilter filter = new CorrelationIdFilter(provider);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/bookings/my");
        request.addHeader(Constants.HEADER_CORRELATION_ID, "corr-abc-123");
        request.addHeader(Constants.HEADER_USER_ID, "user-42");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> innerCorrelationId = new AtomicReference<>();
        FilterChain chain = (req, res) -> innerCorrelationId.set(MDC.get(Constants.MDC_CORRELATION_ID));

        filter.doFilter(request, response, chain);

        assertEquals("corr-abc-123", innerCorrelationId.get());
        assertEquals("corr-abc-123", response.getHeader(Constants.HEADER_CORRELATION_ID));
        assertEquals("0af7651916cd43dd8448eb211c80319c", response.getHeader(Constants.HEADER_TRACE_ID));
        assertEquals("b7ad6b7169203331", response.getHeader(Constants.HEADER_SPAN_ID));

        // Correlation keys are cleaned up, while outer trace keys remain intact for observation filter
        assertNull(MDC.get(Constants.MDC_CORRELATION_ID));
        assertNull(MDC.get(Constants.MDC_USER_ID));
        assertEquals("0af7651916cd43dd8448eb211c80319c", MDC.get(Constants.MDC_TRACE_ID));
        assertEquals("b7ad6b7169203331", MDC.get(Constants.MDC_SPAN_ID));

        verify(span).tag("correlation.id", "corr-abc-123");
        verify(span).tag("user.id", "user-42");
    }
}
