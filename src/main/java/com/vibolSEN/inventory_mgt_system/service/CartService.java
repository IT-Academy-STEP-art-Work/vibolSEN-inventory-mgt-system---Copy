package com.vibolSEN.inventory_mgt_system.service;

import com.vibolSEN.inventory_mgt_system.dto.*;
import com.vibolSEN.inventory_mgt_system.exception.InvalidOperationException;
import com.vibolSEN.inventory_mgt_system.exception.ResourceNotFoundException;
import com.vibolSEN.inventory_mgt_system.model.*;
import com.vibolSEN.inventory_mgt_system.model.enums.CartStatus;
import com.vibolSEN.inventory_mgt_system.repository.CartRepository;
import com.vibolSEN.inventory_mgt_system.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CustomerService customerService;
    private final UserService userService;

    public List<CartDTO> getHeldCarts() {
        return cartRepository.findByStatusOrderByUpdatedAtDesc(CartStatus.HELD).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<CartDTO> getActiveCarts() {
        return cartRepository.findByStatusOrderByUpdatedAtDesc(CartStatus.ACTIVE).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<CartDTO> filterCarts(CartStatus status, Long userId, Long customerId) {
        return cartRepository.filterCarts(status, userId, customerId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public CartDTO getCartById(Long id) {
        return toDTO(findEntityById(id));
    }

    public Cart findEntityById(Long id) {
        return cartRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found with ID: " + id));
    }

    @Transactional
    public CartDTO saveOrHoldCart(CartSaveRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new InvalidOperationException("Cart must contain at least one item to save or hold.");
        }

        final User cartUser = request.getUserId() != null ? userService.findEntityById(request.getUserId()) : null;
        final Customer cartCustomer = request.getCustomerId() != null ? customerService.findEntityById(request.getCustomerId()) : null;

        Cart cart;
        if (request.getCartNumber() != null && !request.getCartNumber().trim().isEmpty()) {
            cart = cartRepository.findByCartNumber(request.getCartNumber().trim())
                    .orElseGet(() -> createNewCartEntity(cartUser, cartCustomer, request.getStatus(), request.getNotes()));
            cart.setUser(cartUser);
            cart.setCustomer(cartCustomer);
            if (request.getStatus() != null) cart.setStatus(request.getStatus());
            if (request.getNotes() != null) cart.setNotes(request.getNotes());
            cart.getItems().clear();
        } else {
            cart = createNewCartEntity(cartUser, cartCustomer, request.getStatus() != null ? request.getStatus() : CartStatus.HELD, request.getNotes());
        }

        for (CartItemSaveRequest itemReq : request.getItems()) {
            if (itemReq.getProductId() == null) {
                throw new InvalidOperationException("Product ID is required for each cart item.");
            }
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + itemReq.getProductId()));

            int qty = itemReq.getQuantity() != null && itemReq.getQuantity() > 0 ? itemReq.getQuantity() : 1;
            BigDecimal price = itemReq.getUnitPrice() != null ? itemReq.getUnitPrice() : product.getUnitPrice();
            BigDecimal discount = itemReq.getDiscountAmount() != null ? itemReq.getDiscountAmount() : BigDecimal.ZERO;

            CartItem item = CartItem.builder()
                    .product(product)
                    .quantity(qty)
                    .unitPrice(price)
                    .discountAmount(discount)
                    .notes(itemReq.getNotes())
                    .build();

            cart.addItem(item);
        }

        Cart saved = cartRepository.save(cart);
        return toDTO(saved);
    }

    @Transactional
    public CartDTO holdCart(Long id, String notes) {
        Cart cart = findEntityById(id);
        cart.setStatus(CartStatus.HELD);
        if (notes != null && !notes.trim().isEmpty()) {
            cart.setNotes(notes.trim());
        }
        return toDTO(cartRepository.save(cart));
    }

    @Transactional
    public CartDTO recallCart(Long id) {
        Cart cart = findEntityById(id);
        cart.setStatus(CartStatus.ACTIVE);
        return toDTO(cartRepository.save(cart));
    }

    @Transactional
    public void deleteCart(Long id) {
        Cart cart = findEntityById(id);
        cartRepository.delete(cart);
    }

    @Transactional
    public void markAsCheckedOut(Long id) {
        if (id == null) return;
        cartRepository.findById(id).ifPresent(c -> {
            c.setStatus(CartStatus.CHECKED_OUT);
            cartRepository.save(c);
        });
    }

    private Cart createNewCartEntity(User user, Customer customer, CartStatus status, String notes) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        String cartNumber = "CRT-" + timestamp + "-" + randomSuffix;

        return Cart.builder()
                .cartNumber(cartNumber)
                .user(user)
                .customer(customer)
                .status(status != null ? status : CartStatus.ACTIVE)
                .notes(notes)
                .build();
    }

    public CartDTO toDTO(Cart cart) {
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalQty = 0;

        List<CartItemDTO> itemDTOs = cart.getItems().stream().map(i -> {
            return CartItemDTO.builder()
                    .id(i.getId())
                    .productId(i.getProduct().getId())
                    .productName(i.getProduct().getName())
                    .productSku(i.getProduct().getSku())
                    .barcode(i.getProduct().getBarcode())
                    .availableStock(i.getProduct().getStockQuantity())
                    .quantity(i.getQuantity())
                    .unitPrice(i.getUnitPrice())
                    .discountAmount(i.getDiscountAmount())
                    .lineTotal(i.getLineTotal())
                    .notes(i.getNotes())
                    .createdAt(i.getCreatedAt())
                    .build();
        }).collect(Collectors.toList());

        for (CartItem i : cart.getItems()) {
            subtotal = subtotal.add(i.getLineTotal());
            totalQty += (i.getQuantity() != null ? i.getQuantity() : 0);
        }

        return CartDTO.builder()
                .id(cart.getId())
                .cartNumber(cart.getCartNumber())
                .userId(cart.getUser() != null ? cart.getUser().getId() : null)
                .userName(cart.getUser() != null ? cart.getUser().getFullName() : null)
                .customerId(cart.getCustomer() != null ? cart.getCustomer().getId() : null)
                .customerName(cart.getCustomer() != null ? cart.getCustomer().getName() : null)
                .customerPhone(cart.getCustomer() != null ? cart.getCustomer().getPhone() : null)
                .status(cart.getStatus())
                .notes(cart.getNotes())
                .items(itemDTOs)
                .subtotal(subtotal)
                .totalQuantity(totalQty)
                .createdAt(cart.getCreatedAt())
                .updatedAt(cart.getUpdatedAt())
                .build();
    }
}
