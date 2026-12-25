package com.example.bookservice.domain;

public class StockEpuiseException extends RuntimeException {

    public StockEpuiseException() {
        super("Plus d’exemplaires");
    }
}
