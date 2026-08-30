package com.vibolSEN.inventory_mgt_system.service;

import com.vibolSEN.inventory_mgt_system.dto.*;
import com.vibolSEN.inventory_mgt_system.exception.InvalidOperationException;
import com.vibolSEN.inventory_mgt_system.exception.ResourceNotFoundException;
import com.vibolSEN.inventory_mgt_system.model.*;
import com.vibolSEN.inventory_mgt_system.model.enums.DiscountType;
import com.vibolSEN.inventory_mgt_system.model.enums.PaymentMethod;
import com.vibolSEN.inventory_mgt_system.model.enums.PaymentStatus;
import com.vibolSEN.inventory_mgt_system.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaleService {

    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final StockService stockService;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final UserService userService;
    private final CartRepository cartRepository;

    @Transactional
    public SaleDTO processCheckout(CheckoutRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new InvalidOperationException("Checkout cart cannot be empty.");
        }
        if (request.getPayments() == null || request.getPayments().isEmpty()) {
            throw new InvalidOperationException("At least one payment method must be provided.");
        }

        // 1. Resolve Customer and Cashier/User if provided
        Customer customer = null;
        if (request.getCustomerId() != null) {
            customer = customerService.findEntityById(request.getCustomerId());
        }

        User user = null;
        if (request.getUserId() != null) {
            user = userService.findEntityById(request.getUserId());
        }

        // Generate unique sale / receipt number
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        String saleNumber = "INV-" + timestamp + "-" + randomSuffix;

        String customerDisplayName = customer != null ? customer.getName() : 
                (request.getCustomerName() != null && !request.getCustomerName().trim().isEmpty() ? 
                        request.getCustomerName().trim() : "Walk-in Customer");

        Sale sale = Sale.builder()
                .saleNumber(saleNumber)
                .customer(customer)
                .user(user)
                .customerName(customerDisplayName)
                .notes(request.getNotes())
                .discountType(request.getDiscountType() != null ? request.getDiscountType() : DiscountType.NONE)
                .discountValue(request.getDiscountValue() != null ? request.getDiscountValue() : BigDecimal.ZERO)
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;

        // 2. Process cart items and deduct stock in real time
        for (CartItemRequest itemReq : request.getItems()) {
            if (itemReq.getQuantity() == null || itemReq.getQuantity() <= 0) {
                throw new InvalidOperationException("Item quantity must be at least 1.");
            }

            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + itemReq.getProductId()));

            BigDecimal unitPrice = product.getUnitPrice();
            BigDecimal itemQty = BigDecimal.valueOf(itemReq.getQuantity());
            BigDecimal itemDiscount = itemReq.getDiscountAmount() != null ? itemReq.getDiscountAmount() : BigDecimal.ZERO;
            BigDecimal lineTotal = unitPrice.multiply(itemQty).subtract(itemDiscount);
            if (lineTotal.compareTo(BigDecimal.ZERO) < 0) {
                lineTotal = BigDecimal.ZERO;
            }

            subtotal = subtotal.add(lineTotal);

            // Real-Time Stock Deduction
            stockService.deductStock(
                    product,
                    itemReq.getQuantity(),
                    "SALE_ORDER",
                    saleNumber,
                    "Sale: " + saleNumber + " (" + itemReq.getQuantity() + "x " + product.getName() + ")"
            );

            SaleItem saleItem = SaleItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .productSku(product.getSku())
                    .unitPrice(unitPrice)
                    .quantity(itemReq.getQuantity())
                    .discountAmount(itemDiscount)
                    .lineTotal(lineTotal)
                    .build();

            sale.addItem(saleItem);
        }

        // 3. Calculate Cart-Level Discounts
        BigDecimal cartDiscountAmount = BigDecimal.ZERO;
        if (sale.getDiscountType() == DiscountType.PERCENTAGE) {
            BigDecimal percent = sale.getDiscountValue().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            cartDiscountAmount = subtotal.multiply(percent).setScale(2, RoundingMode.HALF_UP);
        } else if (sale.getDiscountType() == DiscountType.FIXED) {
            cartDiscountAmount = sale.getDiscountValue();
        }

        if (cartDiscountAmount.compareTo(subtotal) > 0) {
            cartDiscountAmount = subtotal;
        }

        BigDecimal discountedSubtotal = subtotal.subtract(cartDiscountAmount);

        // 4. Calculate Tax
        BigDecimal taxRate = request.getTaxRate() != null ? request.getTaxRate() : BigDecimal.ZERO;
        BigDecimal taxAmount = discountedSubtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal grandTotal = discountedSubtotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        sale.setSubtotal(subtotal);
        sale.setDiscountAmount(cartDiscountAmount);
        sale.setTaxAmount(taxAmount);
        sale.setTotalAmount(grandTotal);

        // 5. Process Multi-Payment / Split Payments
        BigDecimal totalPaid = BigDecimal.ZERO;
        boolean hasCashPayment = false;

        for (PaymentItemRequest pReq : request.getPayments()) {
            if (pReq.getAmount() == null || pReq.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidOperationException("Payment amount must be greater than zero.");
            }

            PaymentMethod method = pReq.getPaymentMethod() != null ? pReq.getPaymentMethod() : PaymentMethod.CASH;
            if (method == PaymentMethod.CASH) {
                hasCashPayment = true;
            }

            totalPaid = totalPaid.add(pReq.getAmount());

            SalePayment payment = SalePayment.builder()
                    .paymentMethod(method)
                    .amount(pReq.getAmount())
                    .referenceNumber(pReq.getReferenceNumber())
                    .notes(pReq.getNotes())
                    .build();

            sale.addPayment(payment);
        }

        if (totalPaid.compareTo(grandTotal) < 0) {
            throw new InvalidOperationException("Insufficient payment. Total Amount: $" + grandTotal + 
                    ", Total Paid: $" + totalPaid);
        }

        BigDecimal change = BigDecimal.ZERO;
        if (totalPaid.compareTo(grandTotal) > 0) {
            if (!hasCashPayment && request.getPayments().size() == 1) {
                throw new InvalidOperationException("Non-cash payment amount ($" + totalPaid + ") cannot exceed total ($" + grandTotal + ").");
            }
            change = totalPaid.subtract(grandTotal).setScale(2, RoundingMode.HALF_UP);
        }

        sale.setPaidAmount(totalPaid.setScale(2, RoundingMode.HALF_UP));
        sale.setChangeAmount(change);
        sale.setPaymentStatus(PaymentStatus.PAID);

        Sale saved = saleRepository.save(sale);

        // Update customer spending and loyalty points
        if (customer != null) {
            customer.addSpendingAndPoints(grandTotal);
            customerRepository.save(customer);
        }

        // Close associated persistent cart if cartId was provided
        if (request.getCartId() != null) {
            cartRepository.findById(request.getCartId()).ifPresent(c -> {
                c.setStatus(com.vibolSEN.inventory_mgt_system.model.enums.CartStatus.CHECKED_OUT);
                cartRepository.save(c);
            });
        }

        return toDTO(saved);
    }

    public List<SaleDTO> searchSales(String query, PaymentStatus status, LocalDateTime start, LocalDateTime end) {
        String cleanQuery = (query != null && !query.trim().isEmpty()) ? query.trim() : null;
        return saleRepository.searchSales(cleanQuery, status, start, end).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<SaleDTO> getSalesByCustomerId(Long customerId) {
        return saleRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public SaleDTO getSaleById(Long id) {
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + id));
        return toDTO(sale);
    }

    public SaleDTO getSaleBySaleNumber(String saleNumber) {
        Sale sale = saleRepository.findBySaleNumber(saleNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with number: " + saleNumber));
        return toDTO(sale);
    }

    public SaleDTO toDTO(Sale sale) {
        List<SaleItemDTO> itemDTOs = sale.getItems().stream()
                .map(i -> SaleItemDTO.builder()
                        .id(i.getId())
                        .productId(i.getProduct().getId())
                        .productName(i.getProductName())
                        .productSku(i.getProductSku())
                        .unitPrice(i.getUnitPrice())
                        .quantity(i.getQuantity())
                        .discountAmount(i.getDiscountAmount())
                        .lineTotal(i.getLineTotal())
                        .build())
                .collect(Collectors.toList());

        List<SalePaymentDTO> paymentDTOs = sale.getPayments().stream()
                .map(p -> SalePaymentDTO.builder()
                        .id(p.getId())
                        .paymentMethod(p.getPaymentMethod())
                        .amount(p.getAmount())
                        .referenceNumber(p.getReferenceNumber())
                        .notes(p.getNotes())
                        .createdAt(p.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return SaleDTO.builder()
                .id(sale.getId())
                .saleNumber(sale.getSaleNumber())
                .subtotal(sale.getSubtotal())
                .discountType(sale.getDiscountType())
                .discountValue(sale.getDiscountValue())
                .discountAmount(sale.getDiscountAmount())
                .taxAmount(sale.getTaxAmount())
                .totalAmount(sale.getTotalAmount())
                .paidAmount(sale.getPaidAmount())
                .changeAmount(sale.getChangeAmount())
                .paymentStatus(sale.getPaymentStatus())
                .customerId(sale.getCustomer() != null ? sale.getCustomer().getId() : null)
                .customerName(sale.getCustomerName())
                .customerPhone(sale.getCustomer() != null ? sale.getCustomer().getPhone() : null)
                .loyaltyPointsEarned(sale.getTotalAmount() != null ? sale.getTotalAmount().intValue() / 10 : 0)
                .userId(sale.getUser() != null ? sale.getUser().getId() : null)
                .userName(sale.getUser() != null ? sale.getUser().getFullName() : null)
                .notes(sale.getNotes())
                .items(itemDTOs)
                .payments(paymentDTOs)
                .createdAt(sale.getCreatedAt())
                .build();
    }
}
