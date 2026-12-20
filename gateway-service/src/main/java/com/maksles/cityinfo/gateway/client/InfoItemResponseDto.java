package com.maksles.cityinfo.gateway.client;

// jedna ciekawostka z info-service
public record InfoItemResponseDto(
        String title,
        String snippet,
        String url,
        String imageUrl
) {
}