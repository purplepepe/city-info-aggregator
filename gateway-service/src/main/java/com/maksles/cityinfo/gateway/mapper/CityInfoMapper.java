package com.maksles.cityinfo.gateway.mapper;

import com.maksles.cityinfo.gateway.dto.CityInfoDto;
import com.maksles.cityinfo.gateway.model.CityAggregate;
import org.mapstruct.Mapper;

// MapStruct sam wygeneruje implementację przy kompilacji
// nazwy pól są takie same, więc zagnieżdżone obiekty (city, weather, info, fx, meta) mapuje automatycznie
@Mapper(componentModel = "spring")
public interface CityInfoMapper {

    CityInfoDto toDto(CityAggregate aggregate);
}