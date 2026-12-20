package com.maksles.cityinfo.info.exception;

import com.maksles.cityinfo.info.dto.ErrorDto;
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

    @ExceptionHandler(CurrencyNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorDto handleCurrencyNotFound(CurrencyNotFoundException exception) {
        return new ErrorDto(exception.getMessage());
    }

    @ExceptionHandler(UnsupportedCurrencyException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorDto handleUnsupportedCurrency(UnsupportedCurrencyException exception) {
        return new ErrorDto(exception.getMessage());
    }

    // nieoczekiwany błąd z Wikipedii lub Frankfurtera - retry i fallback dodamy w etapie 5
    @ExceptionHandler(FeignException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ErrorDto handleExternalApiError(FeignException exception) {
        return new ErrorDto("Unexpected error from external API");
    }
}