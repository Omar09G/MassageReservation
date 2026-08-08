package com.massagereservation.backend.util;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;

public final class TraceIdUtils {

    private TraceIdUtils() {
    }

    public static String getOrCreate(HttpServletRequest request) {
        Object traceId = request.getAttribute("traceId");
        if (traceId == null) {
            String generated = UUID.randomUUID().toString();
            request.setAttribute("traceId", generated);
            return generated;
        }
        return traceId.toString();
    }
}
