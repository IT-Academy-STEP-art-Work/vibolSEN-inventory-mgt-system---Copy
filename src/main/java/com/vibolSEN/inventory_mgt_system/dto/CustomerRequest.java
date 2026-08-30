package com.vibolSEN.inventory_mgt_system.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerRequest {
    private String name;
    private String phone;
    private String email;
    private String address;
    private String notes;
}
