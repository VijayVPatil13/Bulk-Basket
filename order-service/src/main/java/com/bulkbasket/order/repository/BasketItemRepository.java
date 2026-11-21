package com.bulkbasket.order.repository;

import com.bulkbasket.order.model.BasketItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BasketItemRepository extends JpaRepository<BasketItem, Long> {
    List<BasketItem> findByWindowIdAndResidentId(Long windowId, Long residentId);
    List<BasketItem> findByWindowId(Long windowId);
    Optional<BasketItem> findByWindowIdAndResidentIdAndCatalogItemId(Long windowId, Long residentId, Long catalogItemId);
    void deleteByWindowIdAndResidentIdAndCatalogItemId(Long windowId, Long residentId, Long catalogItemId);
    long countByWindowId(Long windowId);
}
