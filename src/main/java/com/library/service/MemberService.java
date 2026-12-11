package com.library.service;

import com.library.dto.MemberRequest;
import com.library.dto.MemberResponse;
import com.library.entity.LoanStatus;
import com.library.entity.Member;
import com.library.exception.BusinessRuleException;
import com.library.exception.ResourceNotFoundException;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final Clock clock;

    public MemberService(MemberRepository memberRepository, LoanRepository loanRepository, Clock clock) {
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
        this.clock = clock;
    }

    @Transactional
    public MemberResponse create(MemberRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("A member with email " + request.email() + " already exists");
        }
        Member member = new Member(request.name(), request.email(), request.phone(), LocalDate.now(clock));
        return MemberResponse.from(memberRepository.save(member));
    }

    @Transactional(readOnly = true)
    public MemberResponse getById(Long id) {
        return MemberResponse.from(findMember(id));
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listAll() {
        return memberRepository.findAll().stream().map(MemberResponse::from).toList();
    }

    @Transactional
    public MemberResponse update(Long id, MemberRequest request) {
        Member member = findMember(id);
        if (!member.getEmail().equals(request.email()) && memberRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("A member with email " + request.email() + " already exists");
        }
        member.setName(request.name());
        member.setEmail(request.email());
        member.setPhone(request.phone());
        return MemberResponse.from(member);
    }

    @Transactional
    public void delete(Long id) {
        Member member = findMember(id);
        if (loanRepository.existsByMemberIdAndStatus(id, LoanStatus.BORROWED)) {
            throw new BusinessRuleException("Member must return all books before being deleted");
        }
        memberRepository.delete(member);
    }

    Member findMember(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member", id));
    }
}
