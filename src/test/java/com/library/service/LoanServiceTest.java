package com.library.service;

import com.library.config.LibraryProperties;
import com.library.dto.BorrowRequest;
import com.library.dto.LoanResponse;
import com.library.entity.Book;
import com.library.entity.Loan;
import com.library.entity.LoanStatus;
import com.library.entity.Member;
import com.library.exception.BusinessRuleException;
import com.library.exception.ResourceNotFoundException;
import com.library.repository.LoanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for LoanService. Mockito gives us fake ("mock") repositories and services,
 * so we test ONLY the borrowing rules, without a database or Spring.
 */
@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);

    @Mock
    private LoanRepository loanRepository;
    @Mock
    private BookService bookService;
    @Mock
    private MemberService memberService;

    private LoanService loanService;
    private Book book;
    private Member member;

    @BeforeEach
    void setUp() {
        // A fixed clock makes "today" always 15 Jan 2026 in these tests
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        LibraryProperties rules = new LibraryProperties(3, 14, 10);
        loanService = new LoanService(loanRepository, bookService, memberService, rules, fixedClock);

        book = new Book("Clean Code", "Robert Martin", "9780132350884", 2008, 1);
        ReflectionTestUtils.setField(book, "id", 10L);
        member = new Member("Asha", "asha@example.com", null, TODAY);
        ReflectionTestUtils.setField(member, "id", 1L);
    }

    @Test
    void borrowCreatesLoanWithDueDateAndReducesCopies() {
        when(memberService.findMember(1L)).thenReturn(member);
        when(bookService.findBook(10L)).thenReturn(book);
        when(loanRepository.countByMemberIdAndStatus(1L, LoanStatus.BORROWED)).thenReturn(0L);
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        LoanResponse loan = loanService.borrow(new BorrowRequest(1L, 10L));

        assertThat(loan.status()).isEqualTo(LoanStatus.BORROWED);
        assertThat(loan.borrowDate()).isEqualTo(TODAY);
        assertThat(loan.dueDate()).isEqualTo(TODAY.plusDays(14));
        assertThat(book.getAvailableCopies()).isZero();
        verify(loanRepository).save(any(Loan.class));
    }

    @Test
    void cannotBorrowWhenNoCopiesAvailable() {
        book.borrowCopy(); // the only copy is already out
        when(memberService.findMember(1L)).thenReturn(member);
        when(bookService.findBook(10L)).thenReturn(book);

        assertThatThrownBy(() -> loanService.borrow(new BorrowRequest(1L, 10L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("No copies");
        verify(loanRepository, never()).save(any());
    }

    @Test
    void cannotBorrowMoreThanTheLimit() {
        when(memberService.findMember(1L)).thenReturn(member);
        when(bookService.findBook(10L)).thenReturn(book);
        when(loanRepository.countByMemberIdAndStatus(1L, LoanStatus.BORROWED)).thenReturn(3L);

        assertThatThrownBy(() -> loanService.borrow(new BorrowRequest(1L, 10L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("limit is 3");
        assertThat(book.getAvailableCopies()).isEqualTo(1); // nothing changed
    }

    @Test
    void cannotBorrowSameBookTwice() {
        when(memberService.findMember(1L)).thenReturn(member);
        when(bookService.findBook(10L)).thenReturn(book);
        when(loanRepository.countByMemberIdAndStatus(1L, LoanStatus.BORROWED)).thenReturn(1L);
        when(loanRepository.existsByMemberIdAndBookIdAndStatus(1L, 10L, LoanStatus.BORROWED)).thenReturn(true);

        assertThatThrownBy(() -> loanService.borrow(new BorrowRequest(1L, 10L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already has a copy");
    }

    @Test
    void returnOnTimeHasNoFine() {
        book.borrowCopy();
        Loan loan = new Loan(book, member, TODAY.minusDays(5), TODAY.plusDays(9));
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));

        LoanResponse result = loanService.returnBook(5L);

        assertThat(result.status()).isEqualTo(LoanStatus.RETURNED);
        assertThat(result.returnDate()).isEqualTo(TODAY);
        assertThat(result.fine()).isZero();
        assertThat(book.getAvailableCopies()).isEqualTo(1);
    }

    @Test
    void lateReturnIsFinedPerDay() {
        book.borrowCopy();
        Loan loan = new Loan(book, member, TODAY.minusDays(18), TODAY.minusDays(4)); // 4 days late
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));

        LoanResponse result = loanService.returnBook(5L);

        assertThat(result.fine()).isEqualTo(40); // 4 days x 10
    }

    @Test
    void cannotReturnTwice() {
        Loan loan = new Loan(book, member, TODAY.minusDays(5), TODAY.plusDays(9));
        loan.markReturned(TODAY, 0);
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> loanService.returnBook(5L))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void returningUnknownLoanGives404Exception() {
        when(loanRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loanService.returnBook(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void fineCalculation() {
        LocalDate due = LocalDate.of(2026, 1, 10);
        assertThat(loanService.calculateFine(due, due.minusDays(1))).isZero(); // early
        assertThat(loanService.calculateFine(due, due)).isZero();              // on the due date
        assertThat(loanService.calculateFine(due, due.plusDays(1))).isEqualTo(10);
        assertThat(loanService.calculateFine(due, due.plusDays(7))).isEqualTo(70);
    }
}
