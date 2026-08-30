package com.vibolSEN.inventory_mgt_system.service;

import com.vibolSEN.inventory_mgt_system.dto.StockAdjustmentRequest;
import com.vibolSEN.inventory_mgt_system.dto.StockTransactionDTO;
import com.vibolSEN.inventory_mgt_system.exception.InsufficientStockException;
import com.vibolSEN.inventory_mgt_system.exception.InvalidOperationException;
import com.vibolSEN.inventory_mgt_system.exception.ResourceNotFoundException;
import com.vibolSEN.inventory_mgt_system.model.Product;
import com.vibolSEN.inventory_mgt_system.model.StockTransaction;
import com.vibolSEN.inventory_mgt_system.model.enums.TransactionType;
import com.vibolSEN.inventory_mgt_system.repository.ProductRepository;
import com.vibolSEN.inventory_mgt_system.repository.StockTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StockService {

    private final ProductRepository productRepository;
    private final StockTransactionRepository stockTransactionRepository;

    /**
     * Deduct stock for a product (e.g. on sale checkout)
     */
    @Transactional
    public StockTransaction deductStock(Product product, int quantity, String referenceType, String referenceId, String notes) {
        if (quantity <= 0) {
            throw new InvalidOperationException("Deduction quantity must be greater than zero.");
        }
        if (product.getStockQuantity() < quantity) {
            throw new InsufficientStockException("Insufficient stock for product '" + product.getName() + 
                    "' (SKU: " + product.getSku() + "). Requested: " + quantity + ", Available: " + product.getStockQuantity());
        }

        int newStock = product.getStockQuantity() - quantity;
        product.setStockQuantity(newStock);
        productRepository.save(product);

        StockTransaction transaction = StockTransaction.builder()
                .product(product)
                .type(TransactionType.SALE)
                .quantityChanged(-quantity)
                .balanceAfter(newStock)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .notes(notes)
                .build();

        return stockTransactionRepository.save(transaction);
    }

    /**
     * Increment stock for a product (e.g. on shipment check-in)
     */
    @Transactional
    public StockTransaction incrementStock(Product product, int quantity, String referenceType, String referenceId, String notes) {
        if (quantity <= 0) {
            return null;
        }

        int newStock = product.getStockQuantity() + quantity;
        product.setStockQuantity(newStock);
        productRepository.save(product);

        StockTransaction transaction = StockTransaction.builder()
                .product(product)
                .type(TransactionType.RECEIVING)
                .quantityChanged(quantity)
                .balanceAfter(newStock)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .notes(notes)
                .build();

        return stockTransactionRepository.save(transaction);
    }

    /**
     * Record damage / audit transaction
     */
    @Transactional
    public StockTransaction recordDamagedStock(Product product, int quantity, String referenceType, String referenceId, String notes) {
        if (quantity <= 0) {
            return null;
        }

        StockTransaction transaction = StockTransaction.builder()
                .product(product)
                .type(TransactionType.DAMAGE)
                .quantityChanged(0) // Damaged during receiving does not add to usable stock
                .balanceAfter(product.getStockQuantity())
                .referenceType(referenceType)
                .referenceId(referenceId)
                .notes(notes != null ? notes : ("Damaged units reported: " + quantity))
                .build();

        return stockTransactionRepository.save(transaction);
    }

    /**
     * Perform manual stock adjustment
     */
    @Transactional
    public StockTransactionDTO adjustStock(StockAdjustmentRequest request) {
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + request.getProductId()));

        int currentStock = product.getStockQuantity();
        int newStock;
        int diff;

        if (request.getNewQuantity() != null) {
            newStock = request.getNewQuantity();
            if (newStock < 0) {
                throw new InvalidOperationException("Stock quantity cannot be negative.");
            }
            diff = newStock - currentStock;
        } else if (request.getQuantityChange() != null) {
            diff = request.getQuantityChange();
            newStock = currentStock + diff;
            if (newStock < 0) {
                throw new InvalidOperationException("Resulting stock quantity cannot be negative.");
            }
        } else {
            throw new InvalidOperationException("Either newQuantity or quantityChange must be provided.");
        }

        product.setStockQuantity(newStock);
        productRepository.save(product);

        TransactionType type = request.getType() != null ? request.getType() : 
                (diff >= 0 ? TransactionType.ADJUSTMENT : TransactionType.DAMAGE);

        StockTransaction transaction = StockTransaction.builder()
                .product(product)
                .type(type)
                .quantityChanged(diff)
                .balanceAfter(newStock)
                .referenceType("MANUAL_ADJUSTMENT")
                .referenceId("ADJ-" + System.currentTimeMillis())
                .notes(request.getNotes() != null ? request.getNotes() : "Manual inventory adjustment")
                .build();

        return toDTO(stockTransactionRepository.save(transaction));
    }

    public List<StockTransactionDTO> getRecentTransactions(int limit) {
        return stockTransactionRepository.findAllByOrderByCreatedAtDesc().stream()
                .limit(limit)
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<StockTransactionDTO> filterTransactions(Long productId, TransactionType type, LocalDateTime start, LocalDateTime end) {
        return stockTransactionRepository.filterTransactions(productId, type, start, end).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public StockTransactionDTO toDTO(StockTransaction tx) {
        return StockTransactionDTO.builder()
                .id(tx.getId())
                .productId(tx.getProduct().getId())
                .productName(tx.getProduct().getName())
                .productSku(tx.getProduct().getSku())
                .type(tx.getType())
                .quantityChanged(tx.getQuantityChanged())
                .balanceAfter(tx.getBalanceAfter())
                .referenceType(tx.getReferenceType())
                .referenceId(tx.getReferenceId())
                .notes(tx.getNotes())
                .createdAt(tx.getCreatedAt())
                .build();
    }
}
