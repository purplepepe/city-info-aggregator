package com.maksles.cityinfo.gateway.controller;

import com.maksles.cityinfo.gateway.command.GetCityInfoCommand;
import com.maksles.cityinfo.gateway.dto.CityInfoDto;
import com.maksles.cityinfo.gateway.mapper.CityInfoMapper;
import com.maksles.cityinfo.gateway.service.CityInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    // komplet danych -> 200 OK, brak części danych -> 206 Partial Content
    @GetMapping("/{city}")
    public ResponseEntity<CityInfoDto> getCityInfo(@PathVariable("city") String city,
                                                   @RequestParam(value = "lang", defaultValue = "pl") String lang,
                                                   @RequestParam(value = "units", defaultValue = "metric") String units) {
        CityInfoDto cityInfo = cityInfoMapper.toDto(cityInfoService.getCityInfo(new GetCityInfoCommand(city, lang, units)));
        HttpStatus status = cityInfo.meta().degraded() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK;
        return ResponseEntity.status(status).body(cityInfo);
    }
}