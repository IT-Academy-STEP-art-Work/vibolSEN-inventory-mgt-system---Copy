package com.vibolSEN.inventory_mgt_system.repository;

import com.vibolSEN.inventory_mgt_system.model.Sale;
import com.vibolSEN.inventory_mgt_system.model.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    Optional<Sale> findBySaleNumber(String saleNumber);

    List<Sale> findAllByOrderByCreatedAtDesc();

    List<Sale> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Sale> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT s FROM Sale s WHERE " +
           "(:query IS NULL OR LOWER(s.saleNumber) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(s.customerName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "(s.customer IS NOT NULL AND (LOWER(s.customer.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(s.customer.phone) LIKE LOWER(CONCAT('%', :query, '%')))) OR " +
           "(s.user IS NOT NULL AND (LOWER(s.user.username) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(s.user.fullName) LIKE LOWER(CONCAT('%', :query, '%'))))) AND " +
           "(:status IS NULL OR s.paymentStatus = :status) AND " +
           "(:startDate IS NULL OR s.createdAt >= :startDate) AND " +
           "(:endDate IS NULL OR s.createdAt <= :endDate) " +
           "ORDER BY s.createdAt DESC")
    List<Sale> searchSales(@Param("query") String query,
                           @Param("status") PaymentStatus status,
                           @Param("startDate") LocalDateTime startDate,
                           @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0) FROM Sale s WHERE s.paymentStatus = 'PAID'")
    BigDecimal calculateTotalRevenue();

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0) FROM Sale s WHERE s.paymentStatus = 'PAID' AND s.createdAt >= :since")
    BigDecimal calculateRevenueSince(@Param("since") LocalDateTime since);
}
