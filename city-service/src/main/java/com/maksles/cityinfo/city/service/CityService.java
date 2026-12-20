package com.maksles.cityinfo.city.service;

import com.maksles.cityinfo.city.client.NominatimClient;
import com.maksles.cityinfo.city.client.NominatimPlaceDto;
import com.maksles.cityinfo.city.command.FindCityCommand;
import com.maksles.cityinfo.city.exception.CityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CityService {

    private final NominatimClient nominatimClient;

    //Nominatim poprawia literówki i brak polskich znaków, zwraca najlepsze dopasowanie
    public NominatimPlaceDto findCity(FindCityCommand command) {
        return nominatimClient.search(command.query(), command.lang()).stream()
                .findFirst()
                .orElseThrow(() -> new CityNotFoundException(command.query()));
    }
}
