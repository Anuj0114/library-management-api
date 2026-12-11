package com.library.dto;

import jakarta.validation.constraints.NotNull;

/** Which member wants which book. */
public record BorrowRequest(
        @NotNull(message = "memberId is required") Long memberId,
        @NotNull(message = "bookId is required") Long bookId) {
}
