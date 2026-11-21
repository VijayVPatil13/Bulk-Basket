package com.bulkbasket.order.repository;

import com.bulkbasket.order.model.CatalogItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CatalogItemRepository extends JpaRepository<CatalogItem, Long> {
    List<CatalogItem> findAllByOrderByNameAsc();
    List<CatalogItem> findByCategoryIgnoreCase(String category);
    Optional<CatalogItem> findByNameIgnoreCase(String name);
    List<CatalogItem> findByNameContainingIgnoreCase(String namePart);
}
