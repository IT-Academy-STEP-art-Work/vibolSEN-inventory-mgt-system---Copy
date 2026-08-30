package com.vibolSEN.inventory_mgt_system.config;

import com.vibolSEN.inventory_mgt_system.dto.CartItemRequest;
import com.vibolSEN.inventory_mgt_system.dto.CheckoutRequest;
import com.vibolSEN.inventory_mgt_system.dto.PaymentItemRequest;
import com.vibolSEN.inventory_mgt_system.model.*;
import com.vibolSEN.inventory_mgt_system.model.enums.*;
import com.vibolSEN.inventory_mgt_system.repository.*;
import com.vibolSEN.inventory_mgt_system.service.SaleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final ShipmentRepository shipmentRepository;
    private final StockTransactionRepository stockTransactionRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final CartRepository cartRepository;
    private final SaleService saleService;

    @Override
    public void run(String... args) {
        if (categoryRepository.count() > 0) {
            log.info("Database already seeded. Skipping initial data load.");
            return;
        }

        log.info("Seeding initial inventory management sample data...");

        // 0. Seed Users & Staff
        userRepository.save(User.builder()
                .username("admin")
                .password("admin123")
                .fullName("System Administrator")
                .email("admin@vibolsen-ims.com")
                .phone("+855 12 000 001")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build());

        User cashierUser = userRepository.save(User.builder()
                .username("cashier1")
                .password("cashier123")
                .fullName("Dara Sok (Lead Cashier)")
                .email("dara.cashier@vibolsen-ims.com")
                .phone("+855 12 000 002")
                .role(Role.CASHIER)
                .status(UserStatus.ACTIVE)
                .build());

        User warehouseUser = userRepository.save(User.builder()
                .username("warehouse1")
                .password("warehouse123")
                .fullName("Vannak Chen (Dock Manager)")
                .email("vannak.warehouse@vibolsen-ims.com")
                .phone("+855 12 000 003")
                .role(Role.WAREHOUSE_STAFF)
                .status(UserStatus.ACTIVE)
                .build());

        // 0.1 Seed Customers & CRM
        Customer custAlice = customerRepository.save(Customer.builder()
                .name("Alice Smith")
                .phone("+855 12 111 222")
                .email("alice.smith@gmail.com")
                .address("St 51, BKK1, Phnom Penh")
                .loyaltyPoints(25)
                .totalSpent(BigDecimal.valueOf(250.00))
                .notes("VIP customer - prefers dark roast coffee")
                .build());

        Customer custBob = customerRepository.save(Customer.builder()
                .name("Bob Jones")
                .phone("+855 17 333 444")
                .email("bob.jones@yahoo.com")
                .address("St 315, Toul Kork, Phnom Penh")
                .loyaltyPoints(10)
                .totalSpent(BigDecimal.valueOf(105.00))
                .notes("Regular customer")
                .build());

        customerRepository.save(Customer.builder()
                .name("Sophea Keo")
                .phone("+855 92 555 666")
                .email("sophea.keo@outlook.com")
                .address("Pub Street Area, Siem Reap")
                .loyaltyPoints(5)
                .totalSpent(BigDecimal.valueOf(50.00))
                .notes("New registered member")
                .build());

        // 1. Seed Categories
        Category catBeverages = categoryRepository.save(Category.builder()
                .name("Beverages")
                .description("Coffee, teas, juices, soft drinks, and mineral water")
                .build());

        Category catGroceries = categoryRepository.save(Category.builder()
                .name("Groceries & Snacks")
                .description("Dry foods, packaged snacks, and grains")
                .build());

        Category catElectronics = categoryRepository.save(Category.builder()
                .name("Electronics & Gadgets")
                .description("Computer accessories, charging cables, and audio gear")
                .build());

        Category catBakery = categoryRepository.save(Category.builder()
                .name("Fresh Bakery")
                .description("Artisan bread, croissants, and pastries")
                .build());

        Category catOffice = categoryRepository.save(Category.builder()
                .name("Office Supplies")
                .description("Notebooks, pens, paper, and desk stationery")
                .build());

        // 2. Seed Suppliers
        Supplier supGlobal = supplierRepository.save(Supplier.builder()
                .name("Global Foods & Beverage Distribution")
                .contactPerson("Michael Chang")
                .email("mchang@globalfoods.com")
                .phone("+855 12 345 678")
                .address("Building 42, Russian Blvd, Phnom Penh")
                .paymentTerms("Net 30")
                .notes("Primary supplier for beverage and snack imports")
                .build());

        Supplier supTech = supplierRepository.save(Supplier.builder()
                .name("TechPrime Distribution Ltd")
                .contactPerson("Sarah Miller")
                .email("orders@techprime.io")
                .phone("+855 17 999 888")
                .address("Unit 108, St 271, Phnom Penh")
                .paymentTerms("Net 15")
                .notes("Certified distributor for consumer tech and accessories")
                .build());

        Supplier supBakery = supplierRepository.save(Supplier.builder()
                .name("Sunrise Bakery Supply Co.")
                .contactPerson("Jean-Luc Dupont")
                .email("contact@sunrisebakery.com")
                .phone("+855 92 111 222")
                .address("St 51, BKK1, Phnom Penh")
                .paymentTerms("Cash on Delivery")
                .notes("Daily fresh bakery deliveries")
                .build());

        Supplier supStationery = supplierRepository.save(Supplier.builder()
                .name("Apex Office & Stationery Inc.")
                .contactPerson("Dara Sok")
                .email("dara@apexoffice.com.kh")
                .phone("+855 88 555 4433")
                .address("Mao Tse Toung Blvd, Phnom Penh")
                .paymentTerms("Net 45")
                .notes("Wholesale office supplies")
                .build());

        // 3. Seed Unified Products
        Product p1 = createProduct("SKU-BEV-001", "Arabica Roast Coffee Beans 500g", "Premium dark roast organic coffee beans", "8851000101", 12.50, 7.20, 45, 10, "bag", catBeverages, supGlobal);
        Product p2 = createProduct("SKU-BEV-002", "Japanese Ceremonial Matcha 100g", "Stone ground grade-A green tea powder", "8851000102", 18.00, 10.50, 8, 10, "can", catBeverages, supGlobal); // Low stock
        createProduct("SKU-BEV-003", "Sparkling Spring Water 500ml", "Naturally carbonated mineral water", "8851000103", 1.50, 0.65, 120, 24, "bottle", catBeverages, supGlobal);

        Product p4 = createProduct("SKU-GRO-001", "Organic Roasted Almonds 250g", "Lightly salted whole roasted almonds", "8851000201", 6.50, 3.80, 35, 10, "pack", catGroceries, supGlobal);
        createProduct("SKU-GRO-002", "Belgian Dark Chocolate 100g", "70% cocoa artisanal chocolate bar", "8851000202", 4.20, 2.10, 4, 8, "bar", catGroceries, supGlobal); // Low stock

        Product p6 = createProduct("SKU-ELE-001", "USB-C Fast Charging Cable 2M", "Braided 100W PD nylon cable", "8851000301", 9.99, 4.00, 60, 15, "pcs", catElectronics, supTech);
        createProduct("SKU-ELE-002", "Wireless ANC Bluetooth Earbuds", "Active noise cancelling with 30h battery", "8851000302", 49.99, 26.00, 18, 5, "set", catElectronics, supTech);
        createProduct("SKU-ELE-003", "Ergonomic Optical Wireless Mouse", "Silent click 2.4GHz rechargeable mouse", "8851000303", 19.50, 9.50, 2, 5, "pcs", catElectronics, supTech); // Low stock

        Product p9 = createProduct("SKU-BAK-001", "French Butter Croissant", "Freshly baked all-butter croissant", "8851000401", 2.20, 0.90, 30, 10, "pcs", catBakery, supBakery);
        createProduct("SKU-BAK-002", "Sourdough Bread Loaf 500g", "Naturally fermented crusty artisan loaf", "8851000402", 3.80, 1.60, 15, 5, "loaf", catBakery, supBakery);

        createProduct("SKU-OFF-001", "Hardcover Bullet Journal A5", "160gsm dotted paper premium journal", "8851000501", 14.00, 6.50, 25, 8, "pcs", catOffice, supStationery);
        createProduct("SKU-OFF-002", "Gel Roller Pens Set (10-pack)", "0.5mm smooth black ink pens", "8851000502", 7.50, 3.20, 40, 10, "box", catOffice, supStationery);

        // 4. Seed Sample Inbound Shipment for Receiving Workflow
        Shipment pendingShipment = Shipment.builder()
                .shipmentNumber("SHP-2026-001")
                .supplier(supGlobal)
                .user(warehouseUser)
                .trackingNumber("TRK-GLB-998822")
                .expectedDate(LocalDate.now().plusDays(2))
                .notes("Inbound stock replenishment for popular beverages and snacks")
                .status(ShipmentStatus.PENDING)
                .totalCost(BigDecimal.valueOf(450.00))
                .build();

        ShipmentItem sItem1 = ShipmentItem.builder()
                .product(p1)
                .orderedQuantity(30)
                .receivedQuantity(0)
                .damagedQuantity(0)
                .unitCost(BigDecimal.valueOf(7.20))
                .itemStatus(ShipmentStatus.PENDING)
                .build();

        ShipmentItem sItem2 = ShipmentItem.builder()
                .product(p2)
                .orderedQuantity(20)
                .receivedQuantity(0)
                .damagedQuantity(0)
                .unitCost(BigDecimal.valueOf(10.50))
                .itemStatus(ShipmentStatus.PENDING)
                .build();

        ShipmentItem sItem3 = ShipmentItem.builder()
                .product(p4)
                .orderedQuantity(25)
                .receivedQuantity(0)
                .damagedQuantity(0)
                .unitCost(BigDecimal.valueOf(3.80))
                .itemStatus(ShipmentStatus.PENDING)
                .build();

        pendingShipment.addItem(sItem1);
        pendingShipment.addItem(sItem2);
        pendingShipment.addItem(sItem3);
        shipmentRepository.save(pendingShipment);

        // 5. Seed a Sample Completed Sale with Multi/Split Payment linked to customer & cashier
        try {
            CheckoutRequest sampleCheckout = CheckoutRequest.builder()
                    .customerId(custAlice.getId())
                    .userId(cashierUser.getId())
                    .customerName(custAlice.getName())
                    .discountType(DiscountType.PERCENTAGE)
                    .discountValue(BigDecimal.valueOf(5)) // 5% discount
                    .taxRate(BigDecimal.valueOf(0.10)) // 10% tax
                    .items(List.of(
                            CartItemRequest.builder().productId(p1.getId()).quantity(2).build(),
                            CartItemRequest.builder().productId(p6.getId()).quantity(1).build(),
                            CartItemRequest.builder().productId(p9.getId()).quantity(3).build()
                    ))
                    // Split Payment demo: $20.00 Cash + Remainder Card
                    .payments(List.of(
                            PaymentItemRequest.builder()
                                    .paymentMethod(PaymentMethod.CASH)
                                    .amount(BigDecimal.valueOf(20.00))
                                    .notes("Cash tendered")
                                    .build(),
                            PaymentItemRequest.builder()
                                    .paymentMethod(PaymentMethod.CARD)
                                    .amount(BigDecimal.valueOf(21.26))
                                    .referenceNumber("AUTH-VISA-9821")
                                    .notes("Visa Card **** 4321")
                                    .build()
                    ))
                    .notes("Initial demo sales transaction for VIP customer")
                    .build();

            saleService.processCheckout(sampleCheckout);
            log.info("Demo sales transaction created with split payment successfully.");
        } catch (Exception e) {
            log.warn("Failed to create sample sale in seeder: {}", e.getMessage());
        }

        // 6. Seed a Persistent Sample Held Cart
        try {
            Cart sampleHeldCart = Cart.builder()
                    .cartNumber("CRT-HELD-001")
                    .customer(custBob)
                    .user(cashierUser)
                    .status(CartStatus.HELD)
                    .notes("Customer stepped out to get ATM cash")
                    .build();

            CartItem cItem1 = CartItem.builder()
                    .product(p2)
                    .quantity(1)
                    .unitPrice(p2.getUnitPrice())
                    .discountAmount(BigDecimal.ZERO)
                    .notes("Japanese Ceremonial Matcha")
                    .build();

            CartItem cItem2 = CartItem.builder()
                    .product(p4)
                    .quantity(2)
                    .unitPrice(p4.getUnitPrice())
                    .discountAmount(BigDecimal.ZERO)
                    .notes("Organic Almonds")
                    .build();

            sampleHeldCart.addItem(cItem1);
            sampleHeldCart.addItem(cItem2);
            cartRepository.save(sampleHeldCart);
            log.info("Sample held cart seeded into database successfully.");
        } catch (Exception e) {
            log.warn("Failed to create sample held cart in seeder: {}", e.getMessage());
        }

        log.info("Sample inventory data seeding completed successfully!");
    }

    private Product createProduct(String sku, String name, String desc, String barcode,
                                  double price, double cost, int stock, int minStock,
                                  String uom, Category cat, Supplier sup) {
        Product p = Product.builder()
                .sku(sku)
                .name(name)
                .description(desc)
                .barcode(barcode)
                .unitPrice(BigDecimal.valueOf(price))
                .costPrice(BigDecimal.valueOf(cost))
                .stockQuantity(stock)
                .minStockLevel(minStock)
                .unitOfMeasure(uom)
                .category(cat)
                .supplier(sup)
                .status(ProductStatus.ACTIVE)
                .build();
        Product saved = productRepository.save(p);

        StockTransaction tx = StockTransaction.builder()
                .product(saved)
                .type(TransactionType.ADJUSTMENT)
                .quantityChanged(stock)
                .balanceAfter(stock)
                .referenceType("INITIAL_INVENTORY")
                .referenceId("INIT-" + saved.getId())
                .notes("Initial catalog stock load")
                .build();
        stockTransactionRepository.save(tx);

        return saved;
    }
}
