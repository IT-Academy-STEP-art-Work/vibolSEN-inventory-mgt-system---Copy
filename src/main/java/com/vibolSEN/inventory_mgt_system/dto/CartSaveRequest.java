package com.vibolSEN.inventory_mgt_system.dto;

import com.vibolSEN.inventory_mgt_system.model.enums.CartStatus;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartSaveRequest {
    private String cartNumber;
    private Long userId;
    private Long customerId;
    private CartStatus status;
    private String notes;
    private List<CartItemSaveRequest> items;
}
