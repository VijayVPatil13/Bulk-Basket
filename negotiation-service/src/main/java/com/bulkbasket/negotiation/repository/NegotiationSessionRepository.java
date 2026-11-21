package com.bulkbasket.negotiation.repository;

import com.bulkbasket.negotiation.model.NegotiationSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NegotiationSessionRepository extends JpaRepository<NegotiationSession, Long> {
    Optional<NegotiationSession> findByWindowId(Long windowId);
    boolean existsByWindowId(Long windowId);
}
