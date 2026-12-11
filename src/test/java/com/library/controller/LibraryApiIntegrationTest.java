package com.library.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests: the whole app starts (controllers + services + H2 database),
 * and MockMvc sends real HTTP requests to it.
 * @Transactional rolls the database back after each test, so tests don't affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class LibraryApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // ---------- helpers ----------
    private long createBook(String isbn, int copies) throws Exception {
        String json = """
                {"title":"Clean Code","author":"Robert Martin","isbn":"%s","publishedYear":2008,"totalCopies":%d}
                """.formatted(isbn, copies);
        MvcResult result = mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return readId(result);
    }

    private long createMember(String email) throws Exception {
        String json = """
                {"name":"Asha","email":"%s","phone":"9876543210"}
                """.formatted(email);
        MvcResult result = mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return readId(result);
    }

    private org.springframework.test.web.servlet.ResultActions borrow(long memberId, long bookId) throws Exception {
        return mockMvc.perform(post("/api/loans/borrow").contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\":%d,\"bookId\":%d}".formatted(memberId, bookId)));
    }

    private long readId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.<Number>read(body, "$.id").longValue();
    }

    // ---------- books ----------
    @Test
    void createAndFetchBook() throws Exception {
        long id = createBook("9780132350884", 2);

        mockMvc.perform(get("/api/books/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Clean Code"))
                .andExpect(jsonPath("$.availableCopies").value(2));
    }

    @Test
    void invalidBookReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"author\":\"X\",\"isbn\":\"123\",\"totalCopies\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("Title is required"))
                .andExpect(jsonPath("$.fieldErrors.isbn").exists())
                .andExpect(jsonPath("$.fieldErrors.totalCopies").exists());
    }

    @Test
    void duplicateIsbnReturns409() throws Exception {
        createBook("9780132350884", 1);
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Copy\",\"author\":\"Y\",\"isbn\":\"9780132350884\",\"totalCopies\":1}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownBookReturns404() throws Exception {
        mockMvc.perform(get("/api/books/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Book not found with id 999"));
    }

    @Test
    void searchBooksWithPaging() throws Exception {
        createBook("9780132350884", 1);
        mockMvc.perform(get("/api/books").param("search", "clean").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    // ---------- members ----------
    @Test
    void invalidEmailReturns400() throws Exception {
        mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Asha\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value("Email must be valid"));
    }

    // ---------- full borrowing flow ----------
    @Test
    void borrowThenReturnFlow() throws Exception {
        long bookId = createBook("9780132350884", 1);
        long memberId = createMember("asha@example.com");

        MvcResult borrowed = borrow(memberId, bookId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BORROWED"))
                .andReturn();
        long loanId = readId(borrowed);

        // the only copy is now out
        mockMvc.perform(get("/api/books/{id}", bookId)).andExpect(jsonPath("$.availableCopies").value(0));

        mockMvc.perform(post("/api/loans/{id}/return", loanId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.fine").value(0));

        mockMvc.perform(get("/api/books/{id}", bookId)).andExpect(jsonPath("$.availableCopies").value(1));
        mockMvc.perform(get("/api/members/{id}/loans", memberId)).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void borrowingUnavailableBookReturns409() throws Exception {
        long bookId = createBook("9780132350884", 1);
        long asha = createMember("asha@example.com");
        long rahul = createMember("rahul@example.com");

        borrow(asha, bookId).andExpect(status().isCreated());
        borrow(rahul, bookId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("No copies")));
    }

    @Test
    void cannotDeleteBookWhileBorrowed() throws Exception {
        long bookId = createBook("9780132350884", 1);
        long memberId = createMember("asha@example.com");
        borrow(memberId, bookId).andExpect(status().isCreated());

        mockMvc.perform(delete("/api/books/{id}", bookId)).andExpect(status().isConflict());
    }

    @Test
    void borrowWithoutIdsReturns400() throws Exception {
        mockMvc.perform(post("/api/loans/borrow").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.memberId").exists());
    }
}
