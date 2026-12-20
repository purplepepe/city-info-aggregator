package com.maksles.cityinfo.info.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record WikipediaQueryDto(@JsonProperty("pages") List<WikipediaPageDto> pages) {
}