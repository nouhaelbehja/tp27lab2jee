package com.example.bookservice.web;

import com.example.bookservice.domain.StockEpuiseException;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrors {

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> champsInvalides(MethodArgumentNotValidException ex) {
        Map<String, String> erreurs = new TreeMap<>();
        ex.getFieldErrors().forEach(e -> erreurs.put(e.getField(), e.getDefaultMessage()));
        return erreurs;
    }

    @ExceptionHandler(StockEpuiseException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> conflict(StockEpuiseException ex) {
        return Map.of("error", ex.getMessage());
    }
}
