package com.bulkbasket.order.service;

import com.bulkbasket.order.dto.OrderDto.CatalogItemRequest;
import com.bulkbasket.order.model.CatalogItem;
import com.bulkbasket.order.repository.CatalogItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogService {

    private final CatalogItemRepository catalogItemRepository;

    public CatalogService(CatalogItemRepository catalogItemRepository) {
        this.catalogItemRepository = catalogItemRepository;
    }

    public List<CatalogItem> getAllCatalogItems() {
        return catalogItemRepository.findAllByOrderByNameAsc();
    }

    public List<CatalogItem> getCatalogItemsByCategory(String category) {
        return catalogItemRepository.findByCategoryIgnoreCase(category);
    }

    public CatalogItem getCatalogItemById(Long id) {
        return catalogItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Catalog item not found: " + id));
    }

    @Transactional
    public CatalogItem createCatalogItem(CatalogItemRequest req) {
        CatalogItem item = new CatalogItem(
                req.name(),
                req.category(),
                req.unit(),
                req.baseUnitPrice(),
                req.imageUrl(),
                req.description()
        );
        return catalogItemRepository.save(item);
    }
}
