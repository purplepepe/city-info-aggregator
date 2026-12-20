package com.maksles.cityinfo.gateway.dto;

public record InfoItemDto(
        String title,
        String snippet,
        String url,
        String imageUrl
) {
}