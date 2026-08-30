package com.vibolSEN.inventory_mgt_system.repository;

import com.vibolSEN.inventory_mgt_system.model.StockTransaction;
import com.vibolSEN.inventory_mgt_system.model.enums.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {

    List<StockTransaction> findByProductIdOrderByCreatedAtDesc(Long productId);

    List<StockTransaction> findByTypeOrderByCreatedAtDesc(TransactionType type);

    List<StockTransaction> findAllByOrderByCreatedAtDesc();

    @Query("SELECT t FROM StockTransaction t WHERE " +
           "(:productId IS NULL OR t.product.id = :productId) AND " +
           "(:type IS NULL OR t.type = :type) AND " +
           "(:startDate IS NULL OR t.createdAt >= :startDate) AND " +
           "(:endDate IS NULL OR t.createdAt <= :endDate) " +
           "ORDER BY t.createdAt DESC")
    List<StockTransaction> filterTransactions(@Param("productId") Long productId,
                                              @Param("type") TransactionType type,
                                              @Param("startDate") LocalDateTime startDate,
                                              @Param("endDate") LocalDateTime endDate);
}
