package com.library.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

/**
 * One borrowing of one book by one member.
 * Many loans can point to the same book and the same member (@ManyToOne).
 */
@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LAZY: don't load the book from the database until we actually use it
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Column(nullable = false)
    private LocalDate borrowDate;

    @Column(nullable = false)
    private LocalDate dueDate;

    private LocalDate returnDate;

    @Column(nullable = false)
    private long fine;

    @Enumerated(EnumType.STRING) // store "BORROWED" as text, not 0/1
    @Column(nullable = false)
    private LoanStatus status;

    protected Loan() {
    }

    public Loan(Book book, Member member, LocalDate borrowDate, LocalDate dueDate) {
        this.book = book;
        this.member = member;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.status = LoanStatus.BORROWED;
        this.fine = 0;
    }

    /** Close this loan and record any late fine. */
    public void markReturned(LocalDate returnDate, long fine) {
        this.returnDate = returnDate;
        this.fine = fine;
        this.status = LoanStatus.RETURNED;
    }

    public Long getId() { return id; }
    public Book getBook() { return book; }
    public Member getMember() { return member; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public long getFine() { return fine; }
    public LoanStatus getStatus() { return status; }
}
