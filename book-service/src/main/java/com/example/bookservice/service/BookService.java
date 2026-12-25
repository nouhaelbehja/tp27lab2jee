package com.example.bookservice.service;

import com.example.bookservice.domain.Book;
import com.example.bookservice.domain.Categorie;
import com.example.bookservice.repo.BookRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BookService {

    private static final String DEVISE = "MAD";

    private final BookRepository repo;
    private final StockService stock;
    private final PricingClient pricing;

    public BookService(BookRepository repo, StockService stock, PricingClient pricing) {
        this.repo = repo;
        this.stock = stock;
        this.pricing = pricing;
    }

    public List<Book> all() {
        return repo.findAll();
    }

    public Book create(Book book) {
        if (repo.existsByTitle(book.getTitle())) {
            throw new IllegalArgumentException("Titre déjà existant");
        }
        if (repo.existsByIsbn(book.getIsbn())) {
            throw new IllegalArgumentException("ISBN déjà existant");
        }
        return repo.save(book);
    }

    public BorrowResult borrow(long id) {
        Book book = stock.emprunter(id);
        PricingClient.Price price = pricing.getPrice(id);
        return new BorrowResult(book.getId(), book.getTitle(), book.getStock(), price.amount(),
                book.getIsbn(), book.getCategorie(), book.getNombreEmprunts(),
                DEVISE, price.source(), book.getDernierEmprunt());
    }

    /** Les quatre premiers champs viennent de l'énoncé, les suivants sont ajoutés. */
    public record BorrowResult(Long id, String title, int stockLeft, double price,
                               String isbn, Categorie categorie, int nombreEmprunts,
                               String devise, PricingClient.PriceSource priceSource, Instant borrowedAt) {
    }
}
