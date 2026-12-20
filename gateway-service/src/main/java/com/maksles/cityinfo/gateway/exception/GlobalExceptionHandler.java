package com.maksles.cityinfo.gateway.exception;

import com.maksles.cityinfo.gateway.dto.ErrorDto;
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

    @ExceptionHandler(CityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorDto handleCityNotFound(CityNotFoundException exception) {
        return new ErrorDto(exception.getMessage());
    }

    // błąd city-service - bez miasta nie ma odpowiedzi częściowej
    @ExceptionHandler(FeignException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ErrorDto handleCityServiceError(FeignException exception) {
        return new ErrorDto("City service is unavailable");
    }
}