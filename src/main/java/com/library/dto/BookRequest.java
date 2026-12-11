package com.library.dto;

import jakarta.validation.constraints.*;

/**
 * Data the client sends to create or update a book.
 * We use a separate DTO (Data Transfer Object) instead of the entity, so clients
 * can't set fields they shouldn't (like id or availableCopies).
 * The annotations are checked automatically when the controller uses @Valid.
 */
public record BookRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotBlank(message = "Author is required")
        @Size(max = 100, message = "Author must be at most 100 characters")
        String author,

        @NotBlank(message = "ISBN is required")
        @Pattern(regexp = "\\d{10}|\\d{13}", message = "ISBN must be 10 or 13 digits")
        String isbn,

        @Min(value = 1000, message = "Published year looks wrong")
        @Max(value = 2100, message = "Published year looks wrong")
        Integer publishedYear,

        @NotNull(message = "Total copies is required")
        @Min(value = 1, message = "Total copies must be at least 1")
        Integer totalCopies) {
}
