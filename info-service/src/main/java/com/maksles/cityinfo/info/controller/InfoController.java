package com.maksles.cityinfo.info.controller;

import com.maksles.cityinfo.info.command.GetInfoCommand;
import com.maksles.cityinfo.info.dto.ErrorDto;
import com.maksles.cityinfo.info.dto.InfoItemDto;
import com.maksles.cityinfo.info.mapper.InfoMapper;
import com.maksles.cityinfo.info.service.InfoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// endpoint wewnętrzny - wołany tylko przez gateway-service
@Tag(name = "Info", description = "Internal endpoint with Wikipedia articles near coordinates")
@RestController
@RequestMapping("/internal/info")
@RequiredArgsConstructor
public class InfoController {

    private final InfoService infoService;
    private final InfoMapper infoMapper;

    @Operation(summary = "Get Wikipedia articles near coordinates")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of nearby articles (may be empty)"),
            @ApiResponse(responseCode = "400", description = "Invalid coordinates, language or limit",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "502", description = "Wikipedia API is unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<InfoItemDto> getInfo(
            @Parameter(description = "Latitude", example = "51.7687")
            @RequestParam("lat") double lat,
            @Parameter(description = "Longitude", example = "19.4570")
            @RequestParam("lon") double lon,
            @Parameter(description = "Wikipedia language", example = "pl")
            @RequestParam(value = "lang", defaultValue = "pl") String lang,
            @Parameter(description = "Maximum number of articles", example = "3")
            @RequestParam(value = "limit", defaultValue = "3") int limit) {
        return infoMapper.toDtos(infoService.getNearbyArticles(new GetInfoCommand(lat, lon, lang, limit)));
    }
}