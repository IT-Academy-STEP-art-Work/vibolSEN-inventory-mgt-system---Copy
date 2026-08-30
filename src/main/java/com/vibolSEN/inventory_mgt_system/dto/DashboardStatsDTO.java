package com.vibolSEN.inventory_mgt_system.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsDTO {
    private long totalProducts;
    private long totalCategories;
    private long totalSuppliers;
    private long totalCustomers;
    private long totalUsers;
    private long lowStockCount;
    private long pendingShipmentsCount;
    private BigDecimal totalSalesRevenue;
    private long totalSalesCount;
    private List<ProductDTO> lowStockProducts;
    private List<StockTransactionDTO> recentTransactions;
}
