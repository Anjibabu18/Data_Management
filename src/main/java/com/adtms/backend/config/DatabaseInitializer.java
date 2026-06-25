package com.adtms.backend.config;

import com.adtms.backend.entity.*;
import com.adtms.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // 1. Initialize Roles
        Role adminRole = initRole(RoleName.ROLE_ADMIN);
        Role managerRole = initRole(RoleName.ROLE_MANAGER);
        Role staffRole = initRole(RoleName.ROLE_STAFF);

        // 2. Initialize Default Users
        initUser("admin", "admin123", "admin@adtms.com", adminRole);
        initUser("manager", "manager123", "manager@adtms.com", managerRole);
        initUser("staff", "staff123", "staff@adtms.com", staffRole);

        // 3. Initialize Sample Categories & Products for demonstration
        if (categoryRepository.count() == 0) {
            Category grains = categoryRepository.save(Category.builder().name("Grains").description("Rice, Wheat, and Cereals").build());
            Category oils = categoryRepository.save(Category.builder().name("Edible Oils").description("Sunflower, Mustard, and Groundnut oils").build());
            Category pulses = categoryRepository.save(Category.builder().name("Pulses").description("Lentils and Beans").build());

            initProduct("PRD-001", "Basmati Rice 1Kg", grains, "Pcs", new BigDecimal("90.00"), new BigDecimal("120.00"), BigDecimal.valueOf(100), BigDecimal.valueOf(20));
            initProduct("PRD-002", "Sunflower Oil 1L", oils, "Ltr", new BigDecimal("130.00"), new BigDecimal("165.00"), BigDecimal.valueOf(80), BigDecimal.valueOf(20));
            initProduct("PRD-003", "Red Lentils (Masoor Dal) 1Kg", pulses, "Pcs", new BigDecimal("75.00"), new BigDecimal("95.00"), BigDecimal.valueOf(10), BigDecimal.valueOf(20)); // low stock
        }

        // One-time migration: Update any existing products with alert threshold < 20 to 20
        java.util.List<Product> existingProducts = productRepository.findAll();
        boolean hasUpdates = false;
        for (Product p : existingProducts) {
            if (p.getMinimumStockAlert() == null || p.getMinimumStockAlert().compareTo(BigDecimal.valueOf(20)) < 0) {
                p.setMinimumStockAlert(BigDecimal.valueOf(20));
                productRepository.save(p);
                hasUpdates = true;
            }
        }
        if (hasUpdates) {
            productRepository.flush();
        }
    }

    private Role initRole(RoleName name) {
        return roleRepository.findByName(name).orElseGet(() -> 
            roleRepository.save(Role.builder().name(name).build())
        );
    }

    private void initUser(String username, String password, String email, Role role) {
        if (!userRepository.existsByUsername(username)) {
            Set<Role> roles = new HashSet<>();
            roles.add(role);
            
            User user = User.builder()
                    .username(username)
                    .password(passwordEncoder.encode(password))
                    .email(email)
                    .status("ACTIVE")
                    .roles(roles)
                    .build();
            userRepository.save(user);
        }
    }

    private void initProduct(String code, String name, Category cat, String unit, BigDecimal purchase, BigDecimal selling, BigDecimal stock, BigDecimal alert) {
        if (!productRepository.existsByProductCode(code)) {
            Product product = Product.builder()
                    .productCode(code)
                    .name(name)
                    .category(cat)
                    .unit(unit)
                    .purchasePrice(purchase)
                    .sellingPrice(selling)
                    .currentStock(stock)
                    .minimumStockAlert(alert)
                    .status("ACTIVE")
                    .build();
            productRepository.save(product);
        }
    }
}
