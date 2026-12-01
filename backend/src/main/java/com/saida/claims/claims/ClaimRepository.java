package com.saida.claims.claims;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ClaimRepository extends JpaRepository<Claim, Long> {
    List<Claim> findByClaimantOrderByIdDesc(String claimant);

    Optional<Claim> findByIdAndClaimant(Long id, String claimant);

    List<Claim> findByStatusOrderByIdAsc(ClaimStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select claim from Claim claim where claim.id = :id")
    Optional<Claim> findForUpdate(@Param("id") long id);
}
