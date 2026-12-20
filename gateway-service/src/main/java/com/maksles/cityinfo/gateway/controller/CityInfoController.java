package com.maksles.cityinfo.gateway.controller;

import com.maksles.cityinfo.gateway.command.GetCityInfoCommand;
import com.maksles.cityinfo.gateway.dto.CityInfoDto;
import com.maksles.cityinfo.gateway.mapper.CityInfoMapper;
import com.maksles.cityinfo.gateway.service.CityInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// jedyny publiczny endpoint systemu
@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CityInfoController {

    private final CityInfoService cityInfoService;
    private final CityInfoMapper cityInfoMapper;

    @GetMapping("/{city}")
    public CityInfoDto getCityInfo(@PathVariable("city") String city,
                                   @RequestParam(value = "lang", defaultValue = "pl") String lang,
                                   @RequestParam(value = "units", defaultValue = "metric") String units) {
        return cityInfoMapper.toDto(cityInfoService.getCityInfo(new GetCityInfoCommand(city, lang, units)));
    }
}