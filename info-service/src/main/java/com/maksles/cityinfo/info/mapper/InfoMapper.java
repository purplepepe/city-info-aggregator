package com.maksles.cityinfo.info.mapper;

import com.maksles.cityinfo.info.client.WikipediaPageDto;
import com.maksles.cityinfo.info.dto.InfoItemDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

// MapStruct sam wygeneruje implementację przy kompilacji
@Mapper(componentModel = "spring")
public interface InfoMapper {

    // brak miniatury -> imageUrl = null (MapStruct sam sprawdza null w thumbnail)
    @Mapping(source = "extract", target = "snippet")
    @Mapping(source = "fullUrl", target = "url")
    @Mapping(source = "thumbnail.source", target = "imageUrl")
    InfoItemDto toDto(WikipediaPageDto page);

    List<InfoItemDto> toDtos(List<WikipediaPageDto> pages);
}