package com.vibolSEN.inventory_mgt_system.dto;

import com.vibolSEN.inventory_mgt_system.model.enums.CartStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartDTO {
    private Long id;
    private String cartNumber;
    private Long userId;
    private String userName;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private CartStatus status;
    private String notes;
    @Builder.Default
    private List<CartItemDTO> items = new ArrayList<>();
    private BigDecimal subtotal;
    private Integer totalQuantity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
