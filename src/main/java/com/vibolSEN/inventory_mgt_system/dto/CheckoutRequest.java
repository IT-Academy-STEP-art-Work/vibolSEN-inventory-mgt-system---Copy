package com.vibolSEN.inventory_mgt_system.dto;

import com.vibolSEN.inventory_mgt_system.model.enums.DiscountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CheckoutRequest {
    @Builder.Default
    private List<CartItemRequest> items = new ArrayList<>();

    @Builder.Default
    private DiscountType discountType = DiscountType.NONE;

    @Builder.Default
    private BigDecimal discountValue = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal taxRate = BigDecimal.ZERO; // e.g. 0.10 for 10%

    @Builder.Default
    private List<PaymentItemRequest> payments = new ArrayList<>();

    private Long customerId;
    private Long userId;
    private Long cartId;
    private String customerName;
    private String notes;
}
