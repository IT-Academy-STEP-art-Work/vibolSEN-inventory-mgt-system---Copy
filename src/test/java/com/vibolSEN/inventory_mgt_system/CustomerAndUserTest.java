package com.vibolSEN.inventory_mgt_system;

import com.vibolSEN.inventory_mgt_system.dto.*;
import com.vibolSEN.inventory_mgt_system.model.Category;
import com.vibolSEN.inventory_mgt_system.model.Product;
import com.vibolSEN.inventory_mgt_system.model.Supplier;
import com.vibolSEN.inventory_mgt_system.model.enums.*;
import com.vibolSEN.inventory_mgt_system.repository.*;
import com.vibolSEN.inventory_mgt_system.service.CartService;
import com.vibolSEN.inventory_mgt_system.service.CustomerService;
import com.vibolSEN.inventory_mgt_system.service.SaleService;
import com.vibolSEN.inventory_mgt_system.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CustomerAndUserTest {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private UserService userService;

    @Autowired
    private CartService cartService;

    @Autowired
    private SaleService saleService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        Category category = categoryRepository.save(Category.builder()
                .name("Test Category " + System.currentTimeMillis())
                .build());

        Supplier supplier = supplierRepository.save(Supplier.builder()
                .name("Test Supplier " + System.currentTimeMillis())
                .build());

        sampleProduct = productRepository.save(Product.builder()
                .sku("TST-PROD-" + System.currentTimeMillis())
                .name("Test Product")
                .unitPrice(BigDecimal.valueOf(50.00))
                .costPrice(BigDecimal.valueOf(25.00))
                .stockQuantity(100)
                .minStockLevel(5)
                .category(category)
                .supplier(supplier)
                .status(ProductStatus.ACTIVE)
                .build());
    }

    @Test
    @DisplayName("User Management: Create user with role and retrieve user details")
    void testUserManagement() {
        UserRequest request = UserRequest.builder()
                .username("cashier_test_" + System.currentTimeMillis())
                .password("secret123")
                .fullName("Test Cashier")
                .email("cashier." + System.currentTimeMillis() + "@test.com")
                .phone("+855 12 999 001")
                .role(Role.CASHIER)
                .status(UserStatus.ACTIVE)
                .build();

        UserDTO created = userService.createUser(request);
        assertNotNull(created.getId());
        assertEquals("Test Cashier", created.getFullName());
        assertEquals(Role.CASHIER, created.getRole());
        assertEquals(UserStatus.ACTIVE, created.getStatus());

        UserDTO fetched = userService.getUserById(created.getId());
        assertEquals(created.getUsername(), fetched.getUsername());
    }

    @Test
    @DisplayName("Customer & Loyalty: Customer purchase accumulates total spent and loyalty points")
    void testCustomerLoyaltyAndSpending() {
        CustomerRequest custReq = CustomerRequest.builder()
                .name("Loyal Customer")
                .phone("+855 12 777 " + (System.currentTimeMillis() % 10000))
                .email("loyal." + System.currentTimeMillis() + "@test.com")
                .address("Phnom Penh")
                .notes("Frequent shopper")
                .build();

        CustomerDTO customerDTO = customerService.createCustomer(custReq);
        assertNotNull(customerDTO.getId());
        assertEquals(0, customerDTO.getLoyaltyPoints());
        assertEquals(BigDecimal.ZERO, customerDTO.getTotalSpent());

        UserRequest userReq = UserRequest.builder()
                .username("cashier_pos_" + System.currentTimeMillis())
                .password("pass")
                .fullName("Cashier On Duty")
                .role(Role.CASHIER)
                .build();
        UserDTO cashierDTO = userService.createUser(userReq);

        // Checkout 2x $50.00 = $100.00 with customer attached
        CheckoutRequest checkout = CheckoutRequest.builder()
                .customerId(customerDTO.getId())
                .userId(cashierDTO.getId())
                .items(List.of(
                        CartItemRequest.builder().productId(sampleProduct.getId()).quantity(2).build()
                ))
                .payments(List.of(
                        PaymentItemRequest.builder().paymentMethod(PaymentMethod.CASH).amount(BigDecimal.valueOf(100.00)).build()
                ))
                .build();

        SaleDTO sale = saleService.processCheckout(checkout);
        assertNotNull(sale.getSaleNumber());
        assertEquals(customerDTO.getId(), sale.getCustomerId());
        assertEquals(cashierDTO.getId(), sale.getUserId());

        // Check updated customer
        CustomerDTO updatedCustomer = customerService.getCustomerById(customerDTO.getId());
        assertEquals(0, BigDecimal.valueOf(100.00).compareTo(updatedCustomer.getTotalSpent()));
        assertEquals(10, updatedCustomer.getLoyaltyPoints(), "100 spent / 10 = 10 loyalty points");
    }

    @Test
    @DisplayName("Persistent Cart: Save/Hold cart in database and recall it")
    void testPersistentCartHoldAndRecall() {
        CustomerRequest custReq = CustomerRequest.builder()
                .name("Cart Customer")
                .phone("+855 88 123 " + (System.currentTimeMillis() % 10000))
                .build();
        CustomerDTO customer = customerService.createCustomer(custReq);

        CartSaveRequest cartReq = CartSaveRequest.builder()
                .customerId(customer.getId())
                .status(CartStatus.HELD)
                .notes("Customer stepped out")
                .items(List.of(
                        CartItemSaveRequest.builder()
                                .productId(sampleProduct.getId())
                                .quantity(3)
                                .unitPrice(sampleProduct.getUnitPrice())
                                .discountAmount(BigDecimal.ZERO)
                                .notes("3x test product")
                                .build()
                ))
                .build();

        CartDTO savedCart = cartService.saveOrHoldCart(cartReq);
        assertNotNull(savedCart.getId());
        assertNotNull(savedCart.getCartNumber());
        assertEquals(CartStatus.HELD, savedCart.getStatus());
        assertEquals(1, savedCart.getItems().size());
        assertEquals(3, savedCart.getTotalQuantity());
        assertEquals(0, BigDecimal.valueOf(150.00).compareTo(savedCart.getSubtotal()));

        // Recall Cart
        CartDTO recalled = cartService.recallCart(savedCart.getId());
        assertEquals(CartStatus.ACTIVE, recalled.getStatus());

        // Checkout using this cart
        CheckoutRequest checkout = CheckoutRequest.builder()
                .cartId(savedCart.getId())
                .customerId(customer.getId())
                .items(List.of(
                        CartItemRequest.builder().productId(sampleProduct.getId()).quantity(3).build()
                ))
                .payments(List.of(
                        PaymentItemRequest.builder().paymentMethod(PaymentMethod.CASH).amount(BigDecimal.valueOf(150.00)).build()
                ))
                .build();

        saleService.processCheckout(checkout);

        CartDTO checkedOutCart = cartService.getCartById(savedCart.getId());
        assertEquals(CartStatus.CHECKED_OUT, checkedOutCart.getStatus());
    }
}
