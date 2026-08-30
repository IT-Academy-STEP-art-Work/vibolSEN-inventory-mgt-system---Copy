package com.vibolSEN.inventory_mgt_system;

import com.vibolSEN.inventory_mgt_system.dto.*;
import com.vibolSEN.inventory_mgt_system.model.*;
import com.vibolSEN.inventory_mgt_system.model.StockTransaction;
import com.vibolSEN.inventory_mgt_system.model.enums.*;
import com.vibolSEN.inventory_mgt_system.repository.*;
import com.vibolSEN.inventory_mgt_system.service.SaleService;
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
class SaleAndStockTrackingTest {

    @Autowired
    private SaleService saleService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StockTransactionRepository stockTransactionRepository;

    private Product testProduct1;
    private Product testProduct2;

    @BeforeEach
    void setUp() {
        Category category = categoryRepository.save(Category.builder()
                .name("Checkout Cat " + System.currentTimeMillis())
                .build());

        Supplier supplier = supplierRepository.save(Supplier.builder()
                .name("Checkout Sup " + System.currentTimeMillis())
                .build());

        testProduct1 = productRepository.save(Product.builder()
                .sku("CHK-001-" + System.currentTimeMillis())
                .name("Item One")
                .unitPrice(BigDecimal.valueOf(20.00))
                .costPrice(BigDecimal.valueOf(10.00))
                .stockQuantity(100)
                .minStockLevel(10)
                .category(category)
                .supplier(supplier)
                .status(ProductStatus.ACTIVE)
                .build());

        testProduct2 = productRepository.save(Product.builder()
                .sku("CHK-002-" + System.currentTimeMillis())
                .name("Item Two")
                .unitPrice(BigDecimal.valueOf(30.00))
                .costPrice(BigDecimal.valueOf(15.00))
                .stockQuantity(50)
                .minStockLevel(5)
                .category(category)
                .supplier(supplier)
                .status(ProductStatus.ACTIVE)
                .build());
    }

    @Test
    @DisplayName("Requirements 2 & 3: Cart Checkout with Discount, Tax, Split Payment, and Real-Time Stock Deduction")
    void testCheckoutWithSplitPaymentAndStockDeduction() {
        // Cart: 2x Item One ($40) + 1x Item Two ($30) = $70 Subtotal
        // Discount: 10% ($7.00) -> $63.00
        // Tax: 10% ($6.30) -> Total $69.30
        // Split Payment: $30.00 Cash + $40.00 Card = $70.00 Paid (Change $0.70)

        CheckoutRequest request = CheckoutRequest.builder()
                .customerName("Jane Doe")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(10))
                .taxRate(BigDecimal.valueOf(0.10))
                .items(List.of(
                        CartItemRequest.builder().productId(testProduct1.getId()).quantity(2).build(),
                        CartItemRequest.builder().productId(testProduct2.getId()).quantity(1).build()
                ))
                .payments(List.of(
                        PaymentItemRequest.builder()
                                .paymentMethod(PaymentMethod.CASH)
                                .amount(BigDecimal.valueOf(30.00))
                                .notes("Part cash")
                                .build(),
                        PaymentItemRequest.builder()
                                .paymentMethod(PaymentMethod.CARD)
                                .amount(BigDecimal.valueOf(40.00))
                                .referenceNumber("CARD-AUTH-999")
                                .notes("Part card")
                                .build()
                ))
                .build();

        SaleDTO sale = saleService.processCheckout(request);

        // Verify calculations
        assertNotNull(sale.getSaleNumber());
        assertEquals(0, new BigDecimal("70.00").compareTo(sale.getSubtotal()));
        assertEquals(0, new BigDecimal("7.00").compareTo(sale.getDiscountAmount()));
        assertEquals(0, new BigDecimal("6.30").compareTo(sale.getTaxAmount()));
        assertEquals(0, new BigDecimal("69.30").compareTo(sale.getTotalAmount()));
        assertEquals(0, new BigDecimal("70.00").compareTo(sale.getPaidAmount()));
        assertEquals(0, new BigDecimal("0.70").compareTo(sale.getChangeAmount()));
        assertEquals(2, sale.getPayments().size());

        // Verify Real-Time Stock Deduction
        Product updatedP1 = productRepository.findById(testProduct1.getId()).orElseThrow();
        Product updatedP2 = productRepository.findById(testProduct2.getId()).orElseThrow();

        assertEquals(98, updatedP1.getStockQuantity(), "Item One stock should be deducted by 2 (100 -> 98)");
        assertEquals(49, updatedP2.getStockQuantity(), "Item Two stock should be deducted by 1 (50 -> 49)");

        // Verify Stock Transaction Audit Trail
        List<StockTransaction> txP1 = stockTransactionRepository.findByProductIdOrderByCreatedAtDesc(testProduct1.getId());
        assertTrue(txP1.stream().anyMatch(t -> t.getType() == TransactionType.SALE && t.getQuantityChanged() == -2));
    }
}
