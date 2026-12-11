package com.library.service;

import com.library.dto.BookRequest;
import com.library.dto.BookResponse;
import com.library.entity.Book;
import com.library.exception.BusinessRuleException;
import com.library.exception.ResourceNotFoundException;
import com.library.repository.BookRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business logic for books. Controllers call this; this calls the repository. */
@Service
public class BookService {

    private final BookRepository bookRepository;

    // Constructor injection: Spring passes in the repository for us
    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    @Transactional
    public BookResponse create(BookRequest request) {
        if (bookRepository.existsByIsbn(request.isbn())) {
            throw new BusinessRuleException("A book with ISBN " + request.isbn() + " already exists");
        }
        Book book = new Book(request.title(), request.author(), request.isbn(),
                request.publishedYear(), request.totalCopies());
        return BookResponse.from(bookRepository.save(book));
    }

    @Transactional(readOnly = true)
    public BookResponse getById(Long id) {
        return BookResponse.from(findBook(id));
    }

    /** List books page by page; if a search word is given, match title or author. */
    @Transactional(readOnly = true)
    public Page<BookResponse> list(String search, Pageable pageable) {
        Page<Book> page = (search == null || search.isBlank())
                ? bookRepository.findAll(pageable)
                : bookRepository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(search, search, pageable);
        return page.map(BookResponse::from);
    }

    @Transactional
    public BookResponse update(Long id, BookRequest request) {
        Book book = findBook(id);
        if (!book.getIsbn().equals(request.isbn()) && bookRepository.existsByIsbn(request.isbn())) {
            throw new BusinessRuleException("A book with ISBN " + request.isbn() + " already exists");
        }
        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setIsbn(request.isbn());
        book.setPublishedYear(request.publishedYear());
        try {
            book.changeTotalCopies(request.totalCopies());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException(e.getMessage());
        }
        // No save() needed: the entity is "managed", so JPA saves changes when the transaction ends
        return BookResponse.from(book);
    }

    @Transactional
    public void delete(Long id) {
        Book book = findBook(id);
        if (book.getBorrowedCopies() > 0) {
            throw new BusinessRuleException("Cannot delete a book while copies are borrowed");
        }
        bookRepository.delete(book);
    }

    Book findBook(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", id));
    }
}
