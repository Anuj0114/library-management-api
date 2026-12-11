package com.library.dto;

import com.library.entity.Loan;
import com.library.entity.LoanStatus;

import java.time.LocalDate;

public record LoanResponse(
        Long id,
        Long bookId,
        String bookTitle,
        Long memberId,
        String memberName,
        LocalDate borrowDate,
        LocalDate dueDate,
        LocalDate returnDate,
        long fine,
        LoanStatus status) {

    public static LoanResponse from(Loan loan) {
        return new LoanResponse(loan.getId(),
                loan.getBook().getId(), loan.getBook().getTitle(),
                loan.getMember().getId(), loan.getMember().getName(),
                loan.getBorrowDate(), loan.getDueDate(), loan.getReturnDate(),
                loan.getFine(), loan.getStatus());
    }
}
