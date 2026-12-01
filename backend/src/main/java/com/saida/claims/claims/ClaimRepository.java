package com.saida.claims.claims;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ClaimRepository extends JpaRepository<Claim, Long> {
    List<Claim> findByClaimantOrderByIdDesc(String claimant);

    @EntityGraph(attributePaths = "history")
    Optional<Claim> findByIdAndClaimant(Long id, String claimant);

    @EntityGraph(attributePaths = "history")
    Optional<Claim> findDetailsById(Long id);

    List<Claim> findByStatusOrderByIdAsc(ClaimStatus status);

    @Query("""
            select new com.saida.claims.claims.ClaimSummary(
                c.id, c.type, c.market, c.currency, c.claimedAmount, c.status, c.assignedOfficer, c.submittedAt
            ) from Claim c order by c.id
            """)
    List<ClaimSummary> findDashboardClaims();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select claim from Claim claim where claim.id = :id")
    Optional<Claim> findForUpdate(@Param("id") long id);
}
