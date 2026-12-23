package com.maksles.cityinfo.weather.config;

import feign.FeignException;
import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;

import java.util.Set;

// zamienia odpowiedź z kodem błędu na wyjątek
// RetryableException = Retryer ponowi zapytanie, każdy inny wyjątek = bez ponawiania
public class ExternalApiErrorDecoder implements ErrorDecoder {

    // 429 - przekroczony limit zapytań, 5xx - chwilowa awaria; 4xx (np. 404) nie ma sensu ponawiać
    private static final Set<Integer> RETRYABLE_STATUSES = Set.of(429, 500, 502, 503, 504);

    @Override
    public Exception decode(String methodKey, Response response) {
        FeignException exception = FeignException.errorStatus(methodKey, response);
        if (RETRYABLE_STATUSES.contains(response.status())) {
            return new RetryableException(response.status(), exception.getMessage(),
                    response.request().httpMethod(), exception, (Long) null, response.request());
        }
        return exception;
    }
}