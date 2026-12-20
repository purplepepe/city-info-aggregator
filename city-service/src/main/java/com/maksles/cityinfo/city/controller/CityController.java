package com.maksles.cityinfo.city.controller;

import com.maksles.cityinfo.city.command.FindCityCommand;
import com.maksles.cityinfo.city.dto.CityDto;
import com.maksles.cityinfo.city.mapper.CityMapper;
import com.maksles.cityinfo.city.service.CityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// endpoint wewnętrzny wołany tylko przez gateway-service
@RestController
@RequestMapping("/internal/city")
@RequiredArgsConstructor
public class CityController {

    private final CityService cityService;
    private final CityMapper cityMapper;

    @GetMapping
    public CityDto findCity(@RequestParam("query") String query,
                            @RequestParam(value = "lang", defaultValue = "pl") String lang) {
        return cityMapper.toDto(cityService.findCity(new FindCityCommand(query, lang)));
    }
}
