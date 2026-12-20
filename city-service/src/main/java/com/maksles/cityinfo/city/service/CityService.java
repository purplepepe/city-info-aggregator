package com.maksles.cityinfo.city.service;

import com.maksles.cityinfo.city.client.NominatimClient;
import com.maksles.cityinfo.city.client.NominatimPlaceDto;
import com.maksles.cityinfo.city.command.FindCityCommand;
import com.maksles.cityinfo.city.exception.CityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CityService {

    private final NominatimClient nominatimClient;

    // Nominatim poprawia literówki i brak polskich znaków, zwraca najlepsze dopasowanie
    // cache: klucz bez względu na wielkość liter, wyjątki nie trafiają do cache
    @Cacheable(cacheNames = "cities", key = "#command.query().toLowerCase() + ':' + #command.lang()")
    public NominatimPlaceDto findCity(FindCityCommand command) {
        return nominatimClient.search(command.query(), command.lang()).stream()
                .findFirst()
                .orElseThrow(() -> new CityNotFoundException(command.query()));
    }
}