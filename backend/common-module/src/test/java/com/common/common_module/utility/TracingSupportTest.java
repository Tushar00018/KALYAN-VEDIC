package com.common.common_module.utility;

import io.micrometer.tracing.CurrentTraceContext;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TracingSupportTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void shouldExtractTraceAndSpanIdsFromActiveTracerSpan() {
        Tracer tracer = mock(Tracer.class);
        Span span = mock(Span.class);
        TraceContext context = mock(TraceContext.class);

        when(tracer.currentSpan()).thenReturn(span);
        when(span.context()).thenReturn(context);
        when(context.traceId()).thenReturn("4bf92f3577b34da6a3ce929d0e0e4736");
        when(context.spanId()).thenReturn("00f067aa0ba902b7");

        assertEquals("4bf92f3577b34da6a3ce929d0e0e4736", TracingSupport.currentTraceId(tracer));
        assertEquals("00f067aa0ba902b7", TracingSupport.currentSpanId(tracer));
    }

    @Test
    void shouldFallbackToMdcWhenTracerAbsent() {
        MDC.put(Constants.MDC_TRACE_ID, "trace-from-mdc");
        MDC.put(Constants.MDC_SPAN_ID, "span-from-mdc");

        assertEquals("trace-from-mdc", TracingSupport.currentTraceId(null));
        assertEquals("span-from-mdc", TracingSupport.currentSpanId(null));
    }

    @Test
    void shouldTagAndRecordErrorSafely() {
        Tracer tracer = mock(Tracer.class);
        Span span = mock(Span.class);
        when(tracer.currentSpan()).thenReturn(span);

        TracingSupport.tagCurrentSpan(tracer, "booking.id", "b-123");
        TracingSupport.tagCurrentSpan(tracer, "empty.key", " ");
        RuntimeException err = new RuntimeException("boom");
        TracingSupport.recordError(tracer, err);

        verify(span).tag("booking.id", "b-123");
        verify(span).error(err);
    }

    @Test
    void shouldInjectW3cTraceParentHeader() {
        Tracer tracer = mock(Tracer.class);
        CurrentTraceContext currentTraceContext = mock(CurrentTraceContext.class);
        TraceContext context = mock(TraceContext.class);
        Propagator propagator = mock(Propagator.class);

        when(tracer.currentTraceContext()).thenReturn(currentTraceContext);
        when(currentTraceContext.context()).thenReturn(context);
        when(context.traceId()).thenReturn("4bf92f3577b34da6a3ce929d0e0e4736");
        when(context.spanId()).thenReturn("00f067aa0ba902b7");
        when(context.sampled()).thenReturn(true);

        doAnswer(invocation -> {
            Map<String, String> carrier = invocation.getArgument(1);
            Propagator.Setter<Map<String, String>> setter = invocation.getArgument(2);
            setter.set(carrier, Constants.HEADER_TRACEPARENT, "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
            return null;
        }).when(propagator).inject(any(), any(), any());

        assertEquals(
                "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
                TracingSupport.injectTraceParent(propagator, tracer)
        );
        assertNull(TracingSupport.injectTraceParent(propagator, null));
    }
}
