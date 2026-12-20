package com.maksles.cityinfo.info.client;

import com.fasterxml.jackson.annotation.JsonProperty;

// gdy w pobliżu nie ma artykułów, Wikipedia w ogóle nie zwraca pola "query" (będzie null)
public record WikipediaResponseDto(@JsonProperty("query") WikipediaQueryDto query) {
}