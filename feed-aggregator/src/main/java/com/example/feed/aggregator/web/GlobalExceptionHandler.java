package com.example.feed.aggregator.web;

import com.example.feed.aggregator.service.FeedBusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT", e.getBindingResult().getAllErrors().get(0).getDefaultMessage());
    }
    @ExceptionHandler(FeedBusinessException.class)
    public ResponseEntity<Map<String, Object>> handleBusiness(FeedBusinessException e) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "FEED_UNAVAILABLE", e.getMessage());
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOther(Exception e) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected server error");
    }
    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("code", code);
        body.put("message", message);
        return new ResponseEntity<Map<String, Object>>(body, status);
    }
}
