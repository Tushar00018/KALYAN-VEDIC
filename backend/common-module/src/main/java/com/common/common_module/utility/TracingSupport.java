package com.common.common_module.utility;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import org.slf4j.MDC;

import java.util.HashMap;
import java.util.Map;

/**
 * Null-safe Micrometer Tracing helpers shared across WebFlux and Servlet microservices.
 */
public final class TracingSupport {

    private TracingSupport() {
    }

    public static String currentTraceId(Tracer tracer) {
        if (tracer != null) {
            Span span = tracer.currentSpan();
            if (span != null && span.context() != null) {
                String traceId = span.context().traceId();
                if (traceId != null && !traceId.isBlank()) {
                    return traceId;
                }
            }
        }
        String mdcTraceId = MDC.get(Constants.MDC_TRACE_ID);
        return (mdcTraceId != null && !mdcTraceId.isBlank()) ? mdcTraceId : null;
    }

    public static String currentSpanId(Tracer tracer) {
        if (tracer != null) {
            Span span = tracer.currentSpan();
            if (span != null && span.context() != null) {
                String spanId = span.context().spanId();
                if (spanId != null && !spanId.isBlank()) {
                    return spanId;
                }
            }
        }
        String mdcSpanId = MDC.get(Constants.MDC_SPAN_ID);
        return (mdcSpanId != null && !mdcSpanId.isBlank()) ? mdcSpanId : null;
    }

    public static void tagCurrentSpan(Tracer tracer, String key, String value) {
        if (tracer == null || key == null || key.isBlank() || value == null || value.isBlank()) {
            return;
        }
        Span span = tracer.currentSpan();
        if (span != null) {
            span.tag(key, value);
        }
    }

    public static void recordError(Tracer tracer, Throwable throwable) {
        if (tracer == null || throwable == null) {
            return;
        }
        Span span = tracer.currentSpan();
        if (span != null) {
            span.error(throwable);
        }
    }

    /**
     * Captures the active W3C traceparent header value (e.g. for async outbox persistence).
     */
    public static String injectTraceParent(Propagator propagator, Tracer tracer) {
        if (tracer == null) {
            return null;
        }
        TraceContext context = tracer.currentTraceContext() != null
                ? tracer.currentTraceContext().context()
                : null;
        if (context == null) {
            Span span = tracer.currentSpan();
            context = span != null ? span.context() : null;
        }
        if (context == null) {
            return null;
        }
        if (propagator != null) {
            Map<String, String> carrier = new HashMap<>();
            propagator.inject(context, carrier, Map::put);
            String traceParent = carrier.get(Constants.HEADER_TRACEPARENT);
            if (traceParent != null && !traceParent.isBlank()) {
                return traceParent;
            }
        }
        return formatW3cTraceParent(context);
    }

    public static String formatW3cTraceParent(TraceContext context) {
        if (context == null || context.traceId() == null || context.spanId() == null) {
            return null;
        }
        String sampled = Boolean.TRUE.equals(context.sampled()) ? "01" : "00";
        return "00-" + context.traceId() + "-" + context.spanId() + "-" + sampled;
    }
}
