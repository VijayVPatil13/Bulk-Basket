package com.bulkbasket.negotiation.repository;

import com.bulkbasket.negotiation.model.NegotiationRoundAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NegotiationRoundAuditRepository extends JpaRepository<NegotiationRoundAudit, Long> {
    List<NegotiationRoundAudit> findByWindowIdOrderByAttemptNumberAsc(Long windowId);
    Optional<NegotiationRoundAudit> findByWindowIdAndAttemptNumber(Long windowId, Integer attemptNumber);
}
