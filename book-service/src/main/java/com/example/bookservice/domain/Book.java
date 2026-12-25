package com.example.bookservice.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;

@Entity
@Table(name = "book")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, unique = true, length = 120)
    private String title;

    @NotBlank
    @Size(max = 80)
    @Column(nullable = false, length = 80)
    private String author;

    @PositiveOrZero
    @Column(nullable = false)
    private int stock;

    // --- Champs ajoutés ---

    @NotNull
    @Pattern(regexp = "\\d{13}", message = "13 chiffres attendus")
    @Column(nullable = false, unique = true, length = 13)
    private String isbn;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categorie categorie = Categorie.AUTRE;

    @Min(1450)
    @Max(2100)
    private int anneePublication;

    @NotBlank
    @Column(nullable = false, length = 30)
    private String langue = "Français";

    /** Compteur tenu par le serveur, mis à jour sous le même verrou que le stock. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(nullable = false)
    private int nombreEmprunts;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Instant dernierEmprunt;

    public Book() {
    }

    public Book(String title, String author, int stock, String isbn, Categorie categorie, int anneePublication) {
        this.title = title;
        this.author = author;
        this.stock = stock;
        this.isbn = isbn;
        this.categorie = categorie;
        this.anneePublication = anneePublication;
    }

    /** Règle métier centralisée dans l'entité : jamais de stock négatif. */
    public void emprunter() {
        if (stock <= 0) {
            throw new StockEpuiseException();
        }
        stock--;
        nombreEmprunts++;
        dernierEmprunt = Instant.now();
    }

    public Long getId() { return id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public Categorie getCategorie() { return categorie; }
    public void setCategorie(Categorie categorie) { this.categorie = categorie; }

    public int getAnneePublication() { return anneePublication; }
    public void setAnneePublication(int anneePublication) { this.anneePublication = anneePublication; }

    public String getLangue() { return langue; }
    public void setLangue(String langue) { this.langue = langue; }

    public int getNombreEmprunts() { return nombreEmprunts; }

    public Instant getDernierEmprunt() { return dernierEmprunt; }
}
