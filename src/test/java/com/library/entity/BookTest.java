package com.library.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Plain unit tests: no Spring, no database, just the Book class. */
class BookTest {

    @Test
    void newBookHasAllCopiesAvailable() {
        Book book = new Book("Clean Code", "Robert Martin", "9780132350884", 2008, 2);
        assertThat(book.getAvailableCopies()).isEqualTo(2);
        assertThat(book.isAvailable()).isTrue();
    }

    @Test
    void borrowAndReturnChangeAvailableCopies() {
        Book book = new Book("Clean Code", "Robert Martin", "9780132350884", 2008, 1);
        book.borrowCopy();
        assertThat(book.getAvailableCopies()).isZero();
        assertThat(book.isAvailable()).isFalse();

        book.returnCopy();
        assertThat(book.getAvailableCopies()).isEqualTo(1);
    }

    @Test
    void cannotBorrowWhenNoCopiesLeft() {
        Book book = new Book("Clean Code", "Robert Martin", "9780132350884", 2008, 1);
        book.borrowCopy();
        assertThatThrownBy(book::borrowCopy).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void changingTotalCopiesKeepsBorrowedCopiesBorrowed() {
        Book book = new Book("Clean Code", "Robert Martin", "9780132350884", 2008, 3);
        book.borrowCopy(); // 1 borrowed, 2 available
        book.changeTotalCopies(5);
        assertThat(book.getTotalCopies()).isEqualTo(5);
        assertThat(book.getAvailableCopies()).isEqualTo(4);
    }

    @Test
    void totalCopiesCannotGoBelowBorrowedCopies() {
        Book book = new Book("Clean Code", "Robert Martin", "9780132350884", 2008, 2);
        book.borrowCopy();
        book.borrowCopy();
        assertThatThrownBy(() -> book.changeTotalCopies(1)).isInstanceOf(IllegalArgumentException.class);
    }
}
