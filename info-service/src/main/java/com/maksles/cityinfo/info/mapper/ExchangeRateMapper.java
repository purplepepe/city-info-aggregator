package com.maksles.cityinfo.info.mapper;

import com.maksles.cityinfo.info.client.FrankfurterRatesDto;
import com.maksles.cityinfo.info.dto.ExchangeRatesDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

// MapStruct sam wygeneruje implementację przy kompilacji
@Mapper(componentModel = "spring")
public interface ExchangeRateMapper {

    // source - stała informacja, skąd pochodzą kursy (wymagana w "meta.sources" gateway)
    @Mapping(source = "base", target = "localCurrency")
    @Mapping(target = "source", constant = "Frankfurter")
    ExchangeRatesDto toDto(FrankfurterRatesDto rates);
}