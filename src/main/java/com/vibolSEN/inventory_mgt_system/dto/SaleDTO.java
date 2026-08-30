package com.vibolSEN.inventory_mgt_system.dto;

import com.vibolSEN.inventory_mgt_system.model.enums.DiscountType;
import com.vibolSEN.inventory_mgt_system.model.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaleDTO {
    private Long id;
    private String saleNumber;
    private BigDecimal subtotal;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal discountAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal changeAmount;
    private PaymentStatus paymentStatus;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private Integer loyaltyPointsEarned;
    private Long userId;
    private String userName;
    private String notes;
    @Builder.Default
    private List<SaleItemDTO> items = new ArrayList<>();
    @Builder.Default
    private List<SalePaymentDTO> payments = new ArrayList<>();
    private LocalDateTime createdAt;
}
