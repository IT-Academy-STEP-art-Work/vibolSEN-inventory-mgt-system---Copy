package com.vibolSEN.inventory_mgt_system.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerDTO {
    private Long id;
    private String name;
    private String phone;
    private String email;
    private String address;
    private Integer loyaltyPoints;
    private BigDecimal totalSpent;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
