package com.genius.cueApply.repository;

import com.genius.cueApply.model.CandidateAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CandidateAccountRepository extends JpaRepository<CandidateAccount, Long> {
    Optional<CandidateAccount> findByEmailIgnoreCase(String email);
    Optional<CandidateAccount> findByCandidateId(String candidateId);

    boolean existsByEmailIgnoreCase(String email);
    boolean existsByCandidateId(String candidateId);
}
