package com.bulkbasket.order.controller;

import com.bulkbasket.order.dto.OrderDto.CatalogItemRequest;
import com.bulkbasket.order.model.CatalogItem;
import com.bulkbasket.order.service.CatalogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ResponseEntity<List<CatalogItem>> getCatalog(
            @RequestParam(required = false) String category) {
        if (category != null && !category.isBlank()) {
            return ResponseEntity.ok(catalogService.getCatalogItemsByCategory(category));
        }
        return ResponseEntity.ok(catalogService.getAllCatalogItems());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CatalogItem> getCatalogItemById(@PathVariable Long id) {
        return ResponseEntity.ok(catalogService.getCatalogItemById(id));
    }

    @PostMapping
    public ResponseEntity<CatalogItem> createCatalogItem(@RequestBody CatalogItemRequest req) {
        return ResponseEntity.ok(catalogService.createCatalogItem(req));
    }
}
