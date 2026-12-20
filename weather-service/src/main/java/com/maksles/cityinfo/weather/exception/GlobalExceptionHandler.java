package com.maksles.cityinfo.weather.exception;

import com.maksles.cityinfo.weather.dto.ErrorDto;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// zamienia wyjątki na odpowiedzi HTTP
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorDto handleValidation(ValidationException exception) {
        return new ErrorDto(exception.getMessage());
    }

    // nieoczekiwany błąd z Open-Meteo
    @ExceptionHandler(FeignException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ErrorDto handleWeatherApiError(FeignException exception) {
        return new ErrorDto("Unexpected error from weather API");
    }
}