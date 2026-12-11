package com.library;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Smoke test: checks that the whole Spring application starts without errors. */
@SpringBootTest
@ActiveProfiles("test")
class LibraryApplicationTests {

    @Test
    void contextLoads() {
    }
}
