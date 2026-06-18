package com.example.yetanotherchat.api;

import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ApiModels.ErrorResponse> handleNotFound(NoSuchElementException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiModels.ErrorResponse(exception.getMessage()));
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<ApiModels.ErrorResponse> handleBadRequest(Exception exception) {
        String message;
        if (exception instanceof MethodArgumentNotValidException) {
            MethodArgumentNotValidException validationException = (MethodArgumentNotValidException) exception;
            message = validationException.getBindingResult().getFieldErrors().isEmpty()
                    ? "Invalid request"
                    : validationException.getBindingResult().getFieldErrors().get(0).getDefaultMessage();
        } else {
            message = exception.getMessage();
        }

        return ResponseEntity.badRequest().body(new ApiModels.ErrorResponse(message));
    }
}

