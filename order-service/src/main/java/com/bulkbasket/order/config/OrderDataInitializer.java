package com.bulkbasket.order.config;

import com.bulkbasket.order.model.BasketItem;
import com.bulkbasket.order.model.CatalogItem;
import com.bulkbasket.order.model.OrderingWindow;
import com.bulkbasket.order.model.WindowStatus;
import com.bulkbasket.order.repository.BasketItemRepository;
import com.bulkbasket.order.repository.CatalogItemRepository;
import com.bulkbasket.order.repository.OrderingWindowRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OrderDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderDataInitializer.class);

    private final CatalogItemRepository catalogItemRepository;
    private final OrderingWindowRepository windowRepository;
    private final BasketItemRepository basketItemRepository;

    public static final String VERIFIED_BROWN_EGGS_URL =
            "https://images.unsplash.com/photo-1582722872445-44dc5f7e3c8f?auto=format&fit=crop&w=600&q=80";

    public static final String FRESH_POTATOES_URL =
            "https://images.unsplash.com/photo-1518977676601-b53f82aba655?auto=format&fit=crop&w=600&q=80";

    public static final String FRESH_CHICKEN_URL =
            "https://images.unsplash.com/photo-1604503468506-a8da13d82791?auto=format&fit=crop&w=600&q=80";

    public static final String FRESH_PANEER_URL =
            "https://images.unsplash.com/photo-1631452180519-c014fe946bc7?auto=format&fit=crop&w=600&q=80";

    public OrderDataInitializer(CatalogItemRepository catalogItemRepository,
                                OrderingWindowRepository windowRepository,
                                BasketItemRepository basketItemRepository) {
        this.catalogItemRepository = catalogItemRepository;
        this.windowRepository = windowRepository;
        this.basketItemRepository = basketItemRepository;
    }

    @Override
    public void run(String... args) {
        // 1. Initial Seed if empty
        if (catalogItemRepository.count() == 0) {
            log.info("Seeding initial catalog items into order_db...");

            List<CatalogItem> items = List.of(
                    new CatalogItem("Organic Whole Milk", "Dairy", "1 Liter", 65.00,
                            "https://images.unsplash.com/photo-1550583724-b2692b85b150?auto=format&fit=crop&w=600&q=80",
                            "Farm fresh pasteurized organic whole milk"),
                    new CatalogItem("Farm Brown Eggs", "Dairy & Eggs", "1 Dozen", 90.00,
                            VERIFIED_BROWN_EGGS_URL,
                            "Grade A free-range organic brown eggs"),
                    new CatalogItem("Whole Wheat Sourdough Bread", "Bakery", "400g Loaf", 55.00,
                            "https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=600&q=80",
                            "Artisan naturally fermented sourdough bread"),
                    new CatalogItem("Hydroponic Spinach", "Produce", "250g Pack", 40.00,
                            "https://images.unsplash.com/photo-1576045057995-568f588f82fb?auto=format&fit=crop&w=600&q=80",
                            "Pesticide-free crisp hydroponically grown baby spinach"),
                    new CatalogItem("Alphonso Mangoes", "Produce", "1 kg Box", 220.00,
                            "https://images.unsplash.com/photo-1553279768-865429fa0078?auto=format&fit=crop&w=600&q=80",
                            "Naturally ripened sweet Ratnagiri Alphonso mangoes"),
                    new CatalogItem("Basmati Royal Rice", "Grains & Staples", "5 kg Bag", 450.00,
                            "https://images.unsplash.com/photo-1586201375761-83865001e31c?auto=format&fit=crop&w=600&q=80",
                            "Aged long-grain aromatic royal basmati rice"),
                    new CatalogItem("Cold-Pressed Sunflower Oil", "Oils & Ghee", "1 Liter Bottle", 180.00,
                            "https://images.unsplash.com/photo-1474979266404-7eaacbcd87c5?auto=format&fit=crop&w=600&q=80",
                            "Pure cold-pressed virgin cooking oil"),
                    new CatalogItem("Organic Red Onions", "Produce", "2 kg Mesh", 70.00,
                            "https://images.unsplash.com/photo-1618512496248-a07fe83aa8cb?auto=format&fit=crop&w=600&q=80",
                            "Farm-sourced pungent red cooking onions"),
                    new CatalogItem("Fresh Roma Tomatoes", "Produce", "1 kg Pack", 45.00,
                            "https://images.unsplash.com/photo-1592924357228-91a4daadcfea?auto=format&fit=crop&w=600&q=80",
                            "Sun-ripened firm red Roma tomatoes"),
                    new CatalogItem("Greek Natural Yogurt", "Dairy", "500g Tub", 85.00,
                            "https://images.unsplash.com/photo-1488477181946-6428a0291777?auto=format&fit=crop&w=600&q=80",
                            "Thick high-protein probiotic natural curd"),
                    new CatalogItem("Farm Fresh Potatoes", "Produce", "2 kg Bag", 60.00,
                            FRESH_POTATOES_URL,
                            "Nutritious farm-fresh harvest potatoes"),
                    new CatalogItem("Fresh Chicken Breast", "Meat & Poultry", "1 kg Pack", 280.00,
                            FRESH_CHICKEN_URL,
                            "Antibiotic-free tender skinless chicken cuts"),
                    new CatalogItem("Fresh Malai Paneer", "Dairy", "500g Pack", 210.00,
                            FRESH_PANEER_URL,
                            "Soft, fresh farm-made cottage cheese block")
            );

            catalogItemRepository.saveAll(items);
            log.info("Catalog items seeded successfully.");
        }

        // 2. Ensure existing database records have updated images and new items are present (idempotent startup update)
        List<CatalogItem> existingCatalog = catalogItemRepository.findAll();
        boolean potatoFound = false;
        boolean chickenFound = false;
        boolean paneerFound = false;

        for (CatalogItem item : existingCatalog) {
            String nameLower = (item.getName() != null) ? item.getName().toLowerCase() : "";

            // A. Update any item matching "potato" or "potatoes"
            if (nameLower.contains("potato")) {
                potatoFound = true;
                if (!FRESH_POTATOES_URL.equals(item.getImageUrl())) {
                    log.info("Updating existing Potato item [{}] imageUrl to [{}]", item.getName(), FRESH_POTATOES_URL);
                    item.setImageUrl(FRESH_POTATOES_URL);
                    catalogItemRepository.save(item);
                }
            }

            // B. Update Farm Brown Eggs
            if (nameLower.contains("egg")) {
                if (!VERIFIED_BROWN_EGGS_URL.equals(item.getImageUrl())) {
                    log.info("Updating existing Egg item [{}] imageUrl to [{}]", item.getName(), VERIFIED_BROWN_EGGS_URL);
                    item.setImageUrl(VERIFIED_BROWN_EGGS_URL);
                    catalogItemRepository.save(item);
                }
            }

            // C. Check Chicken
            if (nameLower.contains("chicken")) {
                chickenFound = true;
                if (!FRESH_CHICKEN_URL.equals(item.getImageUrl())) {
                    log.info("Updating existing Chicken item [{}] imageUrl to [{}]", item.getName(), FRESH_CHICKEN_URL);
                    item.setImageUrl(FRESH_CHICKEN_URL);
                    catalogItemRepository.save(item);
                }
            }

            // D. Check Paneer
            if (nameLower.contains("paneer")) {
                paneerFound = true;
                if (!FRESH_PANEER_URL.equals(item.getImageUrl())) {
                    log.info("Updating existing Paneer item [{}] imageUrl to [{}]", item.getName(), FRESH_PANEER_URL);
                    item.setImageUrl(FRESH_PANEER_URL);
                    catalogItemRepository.save(item);
                }
            }
        }

        // If no Potato item exists at all in existing DB, seed it
        if (!potatoFound) {
            log.info("Seeding 'Farm Fresh Potatoes' into order_db...");
            catalogItemRepository.save(new CatalogItem(
                    "Farm Fresh Potatoes",
                    "Produce",
                    "2 kg Bag",
                    60.00,
                    FRESH_POTATOES_URL,
                    "Nutritious farm-fresh harvest potatoes"
            ));
        }

        // If Chicken does not exist, seed it
        if (!chickenFound) {
            log.info("Seeding 'Fresh Chicken Breast' into order_db...");
            catalogItemRepository.save(new CatalogItem(
                    "Fresh Chicken Breast",
                    "Meat & Poultry",
                    "1 kg Pack",
                    280.00,
                    FRESH_CHICKEN_URL,
                    "Antibiotic-free tender skinless chicken cuts"
            ));
        }

        // If Paneer does not exist, seed it
        if (!paneerFound) {
            log.info("Seeding 'Fresh Malai Paneer' into order_db...");
            catalogItemRepository.save(new CatalogItem(
                    "Fresh Malai Paneer",
                    "Dairy",
                    "500g Pack",
                    210.00,
                    FRESH_PANEER_URL,
                    "Soft, fresh farm-made cottage cheese block"
            ));
        }

        // 3. Seed Window and Resident Baskets if empty
        if (windowRepository.count() == 0) {
            log.info("Seeding initial active ordering window...");

            OrderingWindow window = new OrderingWindow(
                    "Weekend Community Bulk Produce & Pantry Window",
                    LocalDateTime.now().minusHours(2),
                    LocalDateTime.now().plusHours(24),
                    20.0
            );
            window = windowRepository.save(window);

            List<CatalogItem> catalog = catalogItemRepository.findAll();
            if (catalog.size() >= 10) {
                log.info("Seeding resident baskets for windowId={}...", window.getId());

                // Alice (Resident 1, Flat A-101) - residentId: 2
                CatalogItem milk = catalog.get(0);     // 65
                CatalogItem eggs = catalog.get(1);     // 90
                CatalogItem bread = catalog.get(2);    // 55
                CatalogItem spinach = catalog.get(3);  // 40

                basketItemRepository.save(new BasketItem(
                        window.getId(), 2L, "resident1@bulkbasket.com", "Alice Sharma",
                        milk.getId(), milk.getName(), milk.getCategory(), milk.getUnit(), milk.getBaseUnitPrice(), 2
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 2L, "resident1@bulkbasket.com", "Alice Sharma",
                        eggs.getId(), eggs.getName(), eggs.getCategory(), eggs.getUnit(), eggs.getBaseUnitPrice(), 1
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 2L, "resident1@bulkbasket.com", "Alice Sharma",
                        bread.getId(), bread.getName(), bread.getCategory(), bread.getUnit(), bread.getBaseUnitPrice(), 2
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 2L, "resident1@bulkbasket.com", "Alice Sharma",
                        spinach.getId(), spinach.getName(), spinach.getCategory(), spinach.getUnit(), spinach.getBaseUnitPrice(), 1
                ));

                // Bob (Resident 2, Flat A-102) - residentId: 3
                CatalogItem mangoes = catalog.get(4);  // 220
                CatalogItem rice = catalog.get(5);     // 450
                CatalogItem onions = catalog.get(7);   // 70
                CatalogItem tomatoes = catalog.get(8); // 45

                basketItemRepository.save(new BasketItem(
                        window.getId(), 3L, "resident2@bulkbasket.com", "Bob Patel",
                        mangoes.getId(), mangoes.getName(), mangoes.getCategory(), mangoes.getUnit(), mangoes.getBaseUnitPrice(), 2
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 3L, "resident2@bulkbasket.com", "Bob Patel",
                        rice.getId(), rice.getName(), rice.getCategory(), rice.getUnit(), rice.getBaseUnitPrice(), 1
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 3L, "resident2@bulkbasket.com", "Bob Patel",
                        onions.getId(), onions.getName(), onions.getCategory(), onions.getUnit(), onions.getBaseUnitPrice(), 1
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 3L, "resident2@bulkbasket.com", "Bob Patel",
                        tomatoes.getId(), tomatoes.getName(), tomatoes.getCategory(), tomatoes.getUnit(), tomatoes.getBaseUnitPrice(), 2
                ));

                // Charlie (Resident 3, Flat B-201) - residentId: 4
                CatalogItem oil = catalog.get(6);      // 180
                CatalogItem yogurt = catalog.get(9);   // 85

                basketItemRepository.save(new BasketItem(
                        window.getId(), 4L, "resident3@bulkbasket.com", "Charlie Rao",
                        milk.getId(), milk.getName(), milk.getCategory(), milk.getUnit(), milk.getBaseUnitPrice(), 1
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 4L, "resident3@bulkbasket.com", "Charlie Rao",
                        oil.getId(), oil.getName(), oil.getCategory(), oil.getUnit(), oil.getBaseUnitPrice(), 1
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 4L, "resident3@bulkbasket.com", "Charlie Rao",
                        yogurt.getId(), yogurt.getName(), yogurt.getCategory(), yogurt.getUnit(), yogurt.getBaseUnitPrice(), 2
                ));
                basketItemRepository.save(new BasketItem(
                        window.getId(), 4L, "resident3@bulkbasket.com", "Charlie Rao",
                        bread.getId(), bread.getName(), bread.getCategory(), bread.getUnit(), bread.getBaseUnitPrice(), 1
                ));

                log.info("Seeded resident baskets for Alice, Bob, and Charlie successfully.");
            }
        }
    }
}
