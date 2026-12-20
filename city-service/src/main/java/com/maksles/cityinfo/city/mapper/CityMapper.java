package com.maksles.cityinfo.city.mapper;

import com.maksles.cityinfo.city.client.NominatimPlaceDto;
import com.maksles.cityinfo.city.dto.CityDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

// MapStruct sam wygeneruje implementację przy kompilacji
// lat i lon z tekstu na liczbę zmienia automatycznie
@Mapper(componentModel = "spring")
public interface CityMapper {

    @Mapping(source = "address.countryCode", target = "country", qualifiedByName = "toUpperCase")
    CityDto toDto(NominatimPlaceDto place);

    // Nominatim zwraca kod kraju małymi literami ("pl"), standard iso to wielkie litery
    @Named("toUpperCase")
    default String toUpperCase(String value) {
        return value == null ? null : value.toUpperCase();
    }
}
