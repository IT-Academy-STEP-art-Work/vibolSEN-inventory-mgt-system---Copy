package com.vibolSEN.inventory_mgt_system.service;

import com.vibolSEN.inventory_mgt_system.dto.DashboardStatsDTO;
import com.vibolSEN.inventory_mgt_system.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final SaleRepository saleRepository;
    private final ShipmentRepository shipmentRepository;
    private final StockService stockService;
    private final ProductService productService;

    public DashboardStatsDTO getDashboardStats() {
        long totalProducts = productRepository.count();
        long totalCategories = categoryRepository.count();
        long totalSuppliers = supplierRepository.count();
        long totalCustomers = customerRepository.count();
        long totalUsers = userRepository.count();
        long lowStockCount = productRepository.countLowStockProducts();
        long pendingShipments = shipmentRepository.countPendingShipments();
        BigDecimal revenue = saleRepository.calculateTotalRevenue();
        long salesCount = saleRepository.count();

        return DashboardStatsDTO.builder()
                .totalProducts(totalProducts)
                .totalCategories(totalCategories)
                .totalSuppliers(totalSuppliers)
                .totalCustomers(totalCustomers)
                .totalUsers(totalUsers)
                .lowStockCount(lowStockCount)
                .pendingShipmentsCount(pendingShipments)
                .totalSalesRevenue(revenue != null ? revenue : BigDecimal.ZERO)
                .totalSalesCount(salesCount)
                .lowStockProducts(productService.getLowStockProducts())
                .recentTransactions(stockService.getRecentTransactions(8))
                .build();
    }
}
