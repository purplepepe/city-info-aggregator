package com.maksles.cityinfo.city.service;

import com.maksles.cityinfo.city.client.NominatimAddressDto;
import com.maksles.cityinfo.city.client.NominatimClient;
import com.maksles.cityinfo.city.client.NominatimPlaceDto;
import com.maksles.cityinfo.city.command.FindCityCommand;
import com.maksles.cityinfo.city.exception.CityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

// test jednostkowy - bez Springa, klient Nominatim zastąpiony mockiem
@ExtendWith(MockitoExtension.class)
class CityServiceTest {

    @Mock
    private NominatimClient nominatimClient;

    @InjectMocks
    private CityService cityService;

    @Test
    void shouldReturnFirstPlaceWhenNominatimFindsCity() {
        NominatimPlaceDto krakow = new NominatimPlaceDto("Kraków", "50.0619474", "19.9368564",
                new NominatimAddressDto("pl"));
        when(nominatimClient.search("krakow", "pl")).thenReturn(List.of(krakow));

        NominatimPlaceDto result = cityService.findCity(new FindCityCommand("krakow", "pl"));

        assertThat(result).isEqualTo(krakow);
    }

    @Test
    void shouldThrowCityNotFoundWhenNominatimReturnsNoResults() {
        when(nominatimClient.search("xyzqwe123", "pl")).thenReturn(List.of());

        assertThatThrownBy(() -> cityService.findCity(new FindCityCommand("xyzqwe123", "pl")))
                .isInstanceOf(CityNotFoundException.class)
                .hasMessage("City not found: xyzqwe123");
    }
}