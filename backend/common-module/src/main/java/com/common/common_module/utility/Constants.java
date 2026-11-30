package com.common.common_module.utility;

public final class Constants {
    private Constants() {}

    public static final String ROLE = "role";
    public static final String EMAIL = "email";
    public static final String USER_ID = "userId";
    public static final String TOKEN_TYPE = "tokenType";
    public static final String TOKEN_TYPE_ACCESS = "ACCESS";
    public static final String TOKEN_TYPE_REFRESH = "REFRESH";

    public static final String ACCESS_TOKEN = "access_token";
    public static final String REFRESH_TOKEN = "refresh_token";

    public static final String HEADER_CORRELATION_ID = "X-Correlation-Id";
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_EMAIL = "X-User-Email";
    public static final String HEADER_USER_ROLE = "X-User-Role";
    public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";

    public static final String BOOKING_EVENTS_TOPIC = "booking-events";

    public static final String INVALID_DATA = "INVALID_DATA";
    public static final String USER_NOT_FOUND = "USER_NOT_FOUND";
}
