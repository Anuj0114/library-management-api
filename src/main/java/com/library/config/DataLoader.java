package com.library.config;

import com.library.entity.Book;
import com.library.entity.Member;
import com.library.repository.BookRepository;
import com.library.repository.MemberRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Adds a few sample books and members on startup so the API has data to try. Skipped in tests. */
@Component
@Profile("!test")
public class DataLoader implements CommandLineRunner {

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;

    public DataLoader(BookRepository bookRepository, MemberRepository memberRepository) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    public void run(String... args) {
        if (bookRepository.count() > 0) {
            return;
        }
        bookRepository.save(new Book("Clean Code", "Robert C. Martin", "9780132350884", 2008, 3));
        bookRepository.save(new Book("Effective Java", "Joshua Bloch", "9780134685991", 2018, 2));
        bookRepository.save(new Book("Head First Java", "Kathy Sierra", "9780596009205", 2005, 1));
        memberRepository.save(new Member("Asha Verma", "asha@example.com", "9876543210", LocalDate.now()));
        memberRepository.save(new Member("Rahul Mehta", "rahul@example.com", "9123456780", LocalDate.now()));
    }
}
