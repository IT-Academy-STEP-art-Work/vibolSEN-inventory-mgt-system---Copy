package com.vibolSEN.inventory_mgt_system.dto;

import com.vibolSEN.inventory_mgt_system.model.enums.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockAdjustmentRequest {
    private Long productId;
    private Integer newQuantity; // or adjustment offset
    private Integer quantityChange; // +10 or -5
    private TransactionType type; // ADJUSTMENT, DAMAGE, RETURN
    private String notes;
}
