package com.maksles.cityinfo.gateway.model;

import java.time.Instant;
import java.util.List;

// informacje o zapytaniu: kiedy, z jakich źródeł, czy odpowiedź jest niepełna
public record AggregateMeta(
        Instant requestedAt,
        List<String> sources,
        boolean degraded
) {
}