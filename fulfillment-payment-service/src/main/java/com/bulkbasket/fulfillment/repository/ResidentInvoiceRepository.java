package com.bulkbasket.fulfillment.repository;

import com.bulkbasket.fulfillment.model.InvoiceStatus;
import com.bulkbasket.fulfillment.model.ResidentInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResidentInvoiceRepository extends JpaRepository<ResidentInvoice, Long> {
    List<ResidentInvoice> findByWindowId(Long windowId);
    List<ResidentInvoice> findByResidentIdOrderByCreatedAtDesc(Long residentId);
    Optional<ResidentInvoice> findByWindowIdAndResidentId(Long windowId, Long residentId);
    long countByWindowId(Long windowId);
    long countByWindowIdAndStatus(Long windowId, InvoiceStatus status);
}
