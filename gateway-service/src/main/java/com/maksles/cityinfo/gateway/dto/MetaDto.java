package com.maksles.cityinfo.gateway.dto;

import java.time.Instant;
import java.util.List;

public record MetaDto(
        Instant requestedAt,
        List<String> sources,
        boolean degraded
) {
}