package com.library.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/** The same JSON shape for every error, so the client always knows what to expect. */
@JsonInclude(JsonInclude.Include.NON_NULL) // hide "fieldErrors" when there are none
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {
}
