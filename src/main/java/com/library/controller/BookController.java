package com.library.controller;

import jakarta.validation.Valid;
import com.library.dto.BookRequest;
import com.library.dto.BookResponse;
import com.library.service.BookService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoints for books. @RestController = every method returns JSON.
 * The controller is thin: it only receives the request and calls the service.
 */
@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // 201
    public BookResponse create(@Valid @RequestBody BookRequest request) {
        return bookService.create(request);
    }

    // GET /api/books?search=java&page=0&size=10&sort=title
    @GetMapping
    public Page<BookResponse> list(@RequestParam(required = false) String search,
                                   @PageableDefault(size = 10, sort = "title") Pageable pageable) {
        return bookService.list(search, pageable);
    }

    @GetMapping("/{id}")
    public BookResponse getById(@PathVariable Long id) {
        return bookService.getById(id);
    }

    @PutMapping("/{id}")
    public BookResponse update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return bookService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204
    public void delete(@PathVariable Long id) {
        bookService.delete(id);
    }
}
