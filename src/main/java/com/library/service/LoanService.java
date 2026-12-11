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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** The heart of the app: borrowing and returning books, with all the library rules. */
@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookService bookService;
    private final MemberService memberService;
    private final LibraryProperties properties;
    private final Clock clock;

    public LoanService(LoanRepository loanRepository, BookService bookService, MemberService memberService,
                       LibraryProperties properties, Clock clock) {
        this.loanRepository = loanRepository;
        this.bookService = bookService;
        this.memberService = memberService;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Borrow a book. @Transactional means all steps succeed together or none do:
     * we never end up with a loan saved but the copy count unchanged.
     */
    @Transactional
    public LoanResponse borrow(BorrowRequest request) {
        Member member = memberService.findMember(request.memberId());
        Book book = bookService.findBook(request.bookId());

        // Rule 1: a copy must be on the shelf
        if (!book.isAvailable()) {
            throw new BusinessRuleException("No copies of '" + book.getTitle() + "' are available right now");
        }
        // Rule 2: a member can hold at most N books at once
        long active = loanRepository.countByMemberIdAndStatus(member.getId(), LoanStatus.BORROWED);
        if (active >= properties.maxBooksPerMember()) {
            throw new BusinessRuleException("Member already has " + active + " books. The limit is "
                    + properties.maxBooksPerMember());
        }
        // Rule 3: no borrowing two copies of the same book
        if (loanRepository.existsByMemberIdAndBookIdAndStatus(member.getId(), book.getId(), LoanStatus.BORROWED)) {
            throw new BusinessRuleException("Member already has a copy of this book");
        }

        LocalDate today = LocalDate.now(clock);
        book.borrowCopy();
        Loan loan = new Loan(book, member, today, today.plusDays(properties.loanPeriodDays()));
        return LoanResponse.from(loanRepository.save(loan));
    }

    /** Return a book and work out the late fine, if any. */
    @Transactional
    public LoanResponse returnBook(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", loanId));
        if (loan.getStatus() == LoanStatus.RETURNED) {
            throw new BusinessRuleException("This loan was already returned");
        }
        LocalDate today = LocalDate.now(clock);
        loan.markReturned(today, calculateFine(loan.getDueDate(), today));
        loan.getBook().returnCopy();
        return LoanResponse.from(loan);
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> loansOfMember(Long memberId) {
        memberService.findMember(memberId); // 404 if the member doesn't exist
        return loanRepository.findAllByMemberId(memberId).stream().map(LoanResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> overdueLoans() {
        return loanRepository.findOverdue(LoanStatus.BORROWED, LocalDate.now(clock))
                .stream().map(LoanResponse::from).toList();
    }

    /** Fine = days late x fine per day. Returning on or before the due date costs nothing. */
    long calculateFine(LocalDate dueDate, LocalDate returnDate) {
        long daysLate = ChronoUnit.DAYS.between(dueDate, returnDate);
        return daysLate > 0 ? daysLate * properties.finePerDay() : 0;
    }
}
