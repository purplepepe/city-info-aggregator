package com.maksles.cityinfo.info.client;

import com.fasterxml.jackson.annotation.JsonProperty;

// miniatura zdjęcia artykułu
public record WikipediaThumbnailDto(@JsonProperty("source") String source) {
}