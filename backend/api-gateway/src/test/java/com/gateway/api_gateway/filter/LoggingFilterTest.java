package com.gateway.api_gateway.filter;

import com.common.common_module.utility.Constants;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoggingFilterTest {

    @Test
    @SuppressWarnings("unchecked")
    void shouldPropagateCorrelationIdAndExposeTraceAndSpanHeaders() {
        Tracer tracer = mock(Tracer.class);
        Span span = mock(Span.class);
        TraceContext context = mock(TraceContext.class);

        when(tracer.currentSpan()).thenReturn(span);
        when(span.context()).thenReturn(context);
        when(context.traceId()).thenReturn("4bf92f3577b34da6a3ce929d0e0e4736");
        when(context.spanId()).thenReturn("00f067aa0ba902b7");

        ObjectProvider<Tracer> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(tracer);

        LoggingFilter filter = new LoggingFilter(provider);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/bookingService/api/v1/bookings").build());

        WebFilterChain chain = ex -> Mono.empty();
        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        String corrId = exchange.getResponse().getHeaders().getFirst(Constants.HEADER_CORRELATION_ID);
        assertNotNull(corrId);
        assertEquals("4bf92f3577b34da6a3ce929d0e0e4736",
                exchange.getResponse().getHeaders().getFirst(Constants.HEADER_TRACE_ID));
        assertEquals("00f067aa0ba902b7",
                exchange.getResponse().getHeaders().getFirst(Constants.HEADER_SPAN_ID));
        verify(span).tag("correlation.id", corrId);
    }
}
