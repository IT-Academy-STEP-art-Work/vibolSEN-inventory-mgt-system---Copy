package com.vibolSEN.inventory_mgt_system.dto;

import com.vibolSEN.inventory_mgt_system.model.enums.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockTransactionDTO {
    private Long id;
    private Long productId;
    private String productName;
    private String productSku;
    private TransactionType type;
    private Integer quantityChanged;
    private Integer balanceAfter;
    private String referenceType;
    private String referenceId;
    private Long userId;
    private String userName;
    private String notes;
    private LocalDateTime createdAt;
}
