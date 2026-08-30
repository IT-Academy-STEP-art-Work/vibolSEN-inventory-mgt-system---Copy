package com.vibolSEN.inventory_mgt_system.repository;

import com.vibolSEN.inventory_mgt_system.model.Cart;
import com.vibolSEN.inventory_mgt_system.model.enums.CartStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {

    Optional<Cart> findByCartNumber(String cartNumber);

    List<Cart> findByStatusOrderByUpdatedAtDesc(CartStatus status);

    List<Cart> findByUserIdAndStatusOrderByUpdatedAtDesc(Long userId, CartStatus status);

    List<Cart> findByCustomerIdAndStatusOrderByUpdatedAtDesc(Long customerId, CartStatus status);

    @Query("SELECT c FROM Cart c WHERE " +
           "(:status IS NULL OR c.status = :status) AND " +
           "(:userId IS NULL OR c.user.id = :userId) AND " +
           "(:customerId IS NULL OR c.customer.id = :customerId) " +
           "ORDER BY c.updatedAt DESC")
    List<Cart> filterCarts(@Param("status") CartStatus status,
                           @Param("userId") Long userId,
                           @Param("customerId") Long customerId);
}
