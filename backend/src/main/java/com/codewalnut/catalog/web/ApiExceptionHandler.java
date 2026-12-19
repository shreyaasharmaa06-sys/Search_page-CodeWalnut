package com.codewalnut.catalog.web;

import com.codewalnut.catalog.search.InvalidSearchRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    public record ApiError(int status, String error, String message) {
    }

    @ExceptionHandler(InvalidSearchRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalidSearch(InvalidSearchRequestException e) {
        return new ApiError(400, "Bad Request", e.getMessage());
    }
}
