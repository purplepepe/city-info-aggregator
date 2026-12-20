package com.maksles.cityinfo.city.exception;

import com.maksles.cityinfo.city.dto.ErrorDto;
import feign.FeignException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// zmienia wyjątki na odpowiedzi HTTP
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

    // nieoczekiwany błąd z Nominatim
    @ExceptionHandler(FeignException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ErrorDto handleNominatimError(FeignException exception) {
        return new ErrorDto("Unexpected error from geocoding API");
    }

    // przekroczony nasz limit zapytań do Nominatim - klient powinien spróbować za chwilę
    @ExceptionHandler(RequestNotPermitted.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public ErrorDto handleRateLimitExceeded(RequestNotPermitted exception) {
        return new ErrorDto("Too many requests to geocoding API, try again later");
    }
}
