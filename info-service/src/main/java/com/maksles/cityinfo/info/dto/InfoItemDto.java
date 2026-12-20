package com.maksles.cityinfo.info.dto;

// jedna ciekawostka o mieście - nazwy pól zgodne z kontraktem API
public record InfoItemDto(
        String title,
        String snippet,
        String url,
        String imageUrl
) {
}