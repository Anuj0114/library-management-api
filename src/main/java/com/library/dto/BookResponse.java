package com.library.dto;

import com.library.entity.Book;

/** Data we send back to the client for a book. */
public record BookResponse(
        Long id,
        String title,
        String author,
        String isbn,
        Integer publishedYear,
        int totalCopies,
        int availableCopies) {

    public static BookResponse from(Book book) {
        return new BookResponse(book.getId(), book.getTitle(), book.getAuthor(), book.getIsbn(),
                book.getPublishedYear(), book.getTotalCopies(), book.getAvailableCopies());
    }
}
