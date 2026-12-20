package com.maksles.cityinfo.info.controller;

import com.maksles.cityinfo.info.command.GetInfoCommand;
import com.maksles.cityinfo.info.dto.InfoItemDto;
import com.maksles.cityinfo.info.mapper.InfoMapper;
import com.maksles.cityinfo.info.service.InfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// endpoint wewnętrzny - wołany tylko przez gateway-service
@RestController
@RequestMapping("/internal/info")
@RequiredArgsConstructor
public class InfoController {

    private final InfoService infoService;
    private final InfoMapper infoMapper;

    @GetMapping
    public List<InfoItemDto> getInfo(@RequestParam("lat") double lat,
                                     @RequestParam("lon") double lon,
                                     @RequestParam(value = "lang", defaultValue = "pl") String lang,
                                     @RequestParam(value = "limit", defaultValue = "3") int limit) {
        return infoMapper.toDtos(infoService.getNearbyArticles(new GetInfoCommand(lat, lon, lang, limit)));
    }
}