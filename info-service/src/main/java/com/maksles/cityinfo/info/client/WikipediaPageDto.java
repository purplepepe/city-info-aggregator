package com.maksles.cityinfo.info.client;

import com.fasterxml.jackson.annotation.JsonProperty;

// jeden artykuł z Wikipedii: tytuł, początek opisu, link i miniatura (może jej nie być)
public record WikipediaPageDto(
        String title,
        String extract,
        @JsonProperty("fullurl") String fullUrl,
        WikipediaThumbnailDto thumbnail
) {
}