package com.maksles.cityinfo.info.service;

import com.maksles.cityinfo.info.client.WikipediaClient;
import com.maksles.cityinfo.info.client.WikipediaPageDto;
import com.maksles.cityinfo.info.client.WikipediaQueryDto;
import com.maksles.cityinfo.info.client.WikipediaResponseDto;
import com.maksles.cityinfo.info.command.GetInfoCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

// test jednostkowy - bez Springa, klient Wikipedii zastąpiony mockiem
@ExtendWith(MockitoExtension.class)
class InfoServiceTest {

    @Mock
    private WikipediaClient wikipediaClient;

    private InfoService infoService;

    // serwis tworzymy ręcznie, bo szablon adresu przychodzi z @Value
    @BeforeEach
    void setUp() {
        infoService = new InfoService(wikipediaClient, "https://%s.wikipedia.org");
    }

    // mock odpowie tylko na angielską Wikipedię i współrzędne w formacie "lat|lon"
    @Test
    void shouldCallWikipediaInRequestedLanguageWithFormattedCoordinates() {
        WikipediaPageDto page = new WikipediaPageDto("Main Square", "Main square of Kraków.",
                "https://en.wikipedia.org/wiki/Main_Square", null);
        when(wikipediaClient.searchNearby(URI.create("https://en.wikipedia.org"), "50.061400|19.938300", 2))
                .thenReturn(new WikipediaResponseDto(new WikipediaQueryDto(List.of(page))));

        List<WikipediaPageDto> result = infoService.getNearbyArticles(new GetInfoCommand(50.0614, 19.9383, "en", 2));

        assertThat(result).containsExactly(page);
    }

    @Test
    void shouldReturnEmptyListWhenWikipediaFindsNothing() {
        when(wikipediaClient.searchNearby(URI.create("https://pl.wikipedia.org"), "-41.300000|-112.700000", 3))
                .thenReturn(new WikipediaResponseDto(null));

        List<WikipediaPageDto> result = infoService.getNearbyArticles(new GetInfoCommand(-41.3, -112.7, "pl", 3));

        assertThat(result).isEmpty();
    }
}