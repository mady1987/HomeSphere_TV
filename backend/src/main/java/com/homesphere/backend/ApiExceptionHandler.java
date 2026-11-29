package com.homesphere.backend;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ApiFailure.class)
    public ResponseEntity<ApiModels.ErrorResponse> safeFailure(ApiFailure failure) {
        return ResponseEntity.status(failure.status()).body(new ApiModels.ErrorResponse(failure.getMessage()));
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiModels.ErrorResponse> safeFailure(Exception ignored) {
        return ResponseEntity.internalServerError().body(new ApiModels.ErrorResponse("Request failed. Check the local backend and try again."));
    }
}
