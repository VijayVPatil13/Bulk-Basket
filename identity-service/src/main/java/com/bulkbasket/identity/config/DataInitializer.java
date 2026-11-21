package com.bulkbasket.identity.config;

import com.bulkbasket.identity.model.Role;
import com.bulkbasket.identity.model.User;
import com.bulkbasket.identity.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        log.info("Verifying and seeding initial users into identity_db...");

        // 1. Building Admin
        seedOrUpdateUser(
                "admin@bulkbasket.com",
                "Admin@123",
                "Building Admin",
                Role.ADMIN,
                "Palm Heights Community",
                "ADMIN-01");

        // 2. Residents
        seedOrUpdateUser(
                "resident1@bulkbasket.com",
                "Resident@123",
                "Alice Sharma",
                Role.RESIDENT,
                "Palm Heights Community",
                "A-101");
        seedOrUpdateUser(
                "resident2@bulkbasket.com",
                "Resident@123",
                "Bob Patel",
                Role.RESIDENT,
                "Palm Heights Community",
                "A-102");
        seedOrUpdateUser(
                "resident3@bulkbasket.com",
                "Resident@123",
                "Charlie Rao",
                Role.RESIDENT,
                "Palm Heights Community",
                "B-201");

        // 3. Vendor
        seedOrUpdateUser(
                "vendor@bulkbasket.com",
                "Vendor@123",
                "FreshFarms Wholesale Ltd.",
                Role.VENDOR,
                "City Central Market",
                "VENDOR-HUB");

        log.info("Initial user seeding verification complete: 1 Admin, 3 Residents, 1 Vendor verified.");
    }

    private void seedOrUpdateUser(String email, String rawPassword, String fullName, Role role, String buildingName,
            String flatNumber) {
        userRepository.findByEmail(email).ifPresentOrElse(user -> {
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setFullName(fullName);
            user.setRole(role);
            user.setBuildingName(buildingName);
            user.setFlatNumber(flatNumber);
            userRepository.save(user);
            log.info("Updated seeded user password & profile: {}", email);
        }, () -> {
            User user = new User(
                    email,
                    passwordEncoder.encode(rawPassword),
                    fullName,
                    role,
                    buildingName,
                    flatNumber);
            userRepository.save(user);
            log.info("Created seeded user: {}", email);
        });
    }
}
