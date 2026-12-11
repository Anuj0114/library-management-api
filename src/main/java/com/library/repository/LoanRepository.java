package com.library.repository;

import com.library.entity.Loan;
import com.library.entity.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    long countByMemberIdAndStatus(Long memberId, LoanStatus status);

    boolean existsByMemberIdAndBookIdAndStatus(Long memberId, Long bookId, LoanStatus status);

    boolean existsByMemberIdAndStatus(Long memberId, LoanStatus status);

    // JOIN FETCH loads book + member in the same query (avoids the "N+1 query" problem)
    @Query("SELECT l FROM Loan l JOIN FETCH l.book JOIN FETCH l.member WHERE l.member.id = :memberId ORDER BY l.borrowDate DESC")
    List<Loan> findAllByMemberId(Long memberId);

    @Query("SELECT l FROM Loan l JOIN FETCH l.book JOIN FETCH l.member WHERE l.status = :status AND l.dueDate < :today ORDER BY l.dueDate")
    List<Loan> findOverdue(LoanStatus status, LocalDate today);
}
