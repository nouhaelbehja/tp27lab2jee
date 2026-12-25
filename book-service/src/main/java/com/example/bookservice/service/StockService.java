package com.example.bookservice.service;

import com.example.bookservice.domain.Book;
import com.example.bookservice.repo.BookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockService {

    private final BookRepository repo;

    public StockService(BookRepository repo) {
        this.repo = repo;
    }

    /** Transaction courte : le verrou est libéré avant l'appel HTTP vers pricing-service. */
    @Transactional
    public Book emprunter(long id) {
        Book book = repo.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Livre introuvable"));
        book.emprunter();
        return book;
    }
}
