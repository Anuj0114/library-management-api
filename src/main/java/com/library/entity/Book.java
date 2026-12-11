package com.library.entity;

import jakarta.persistence.*;

/**
 * A book in the library. @Entity means JPA maps this class to a "books" table.
 * We keep two counts: totalCopies (owned) and availableCopies (on the shelf now).
 */
@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // database auto-increments the id
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false, unique = true)
    private String isbn;

    private Integer publishedYear;

    @Column(nullable = false)
    private int totalCopies;

    @Column(nullable = false)
    private int availableCopies;

    protected Book() {
        // JPA needs a no-argument constructor
    }

    public Book(String title, String author, String isbn, Integer publishedYear, int totalCopies) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.publishedYear = publishedYear;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
    }

    /** Take one copy off the shelf. Caller must check isAvailable() first. */
    public void borrowCopy() {
        if (availableCopies <= 0) {
            throw new IllegalStateException("No copies available");
        }
        availableCopies--;
    }

    /** Put one copy back on the shelf. */
    public void returnCopy() {
        if (availableCopies < totalCopies) {
            availableCopies++;
        }
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    public int getBorrowedCopies() {
        return totalCopies - availableCopies;
    }

    // ----- getters and setters -----
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public Integer getPublishedYear() { return publishedYear; }
    public void setPublishedYear(Integer publishedYear) { this.publishedYear = publishedYear; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }

    /**
     * Change how many copies the library owns. Copies that are currently
     * borrowed stay borrowed, so available = newTotal - borrowed.
     */
    public void changeTotalCopies(int newTotal) {
        int borrowed = getBorrowedCopies();
        if (newTotal < borrowed) {
            throw new IllegalArgumentException("Total copies cannot be less than borrowed copies (" + borrowed + ")");
        }
        this.totalCopies = newTotal;
        this.availableCopies = newTotal - borrowed;
    }
}
