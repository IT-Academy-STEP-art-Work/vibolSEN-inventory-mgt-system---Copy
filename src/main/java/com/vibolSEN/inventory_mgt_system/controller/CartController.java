package com.vibolSEN.inventory_mgt_system.controller;

import com.vibolSEN.inventory_mgt_system.dto.ApiResponse;
import com.vibolSEN.inventory_mgt_system.dto.CartDTO;
import com.vibolSEN.inventory_mgt_system.dto.CartSaveRequest;
import com.vibolSEN.inventory_mgt_system.model.enums.CartStatus;
import com.vibolSEN.inventory_mgt_system.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/carts")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CartDTO>>> getCarts(
            @RequestParam(required = false) CartStatus status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long customerId) {
        List<CartDTO> list = cartService.filterCarts(status, userId, customerId);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/held")
    public ResponseEntity<ApiResponse<List<CartDTO>>> getHeldCarts() {
        List<CartDTO> list = cartService.getHeldCarts();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<CartDTO>>> getActiveCarts() {
        List<CartDTO> list = cartService.getActiveCarts();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CartDTO>> getCartById(@PathVariable Long id) {
        CartDTO cart = cartService.getCartById(id);
        return ResponseEntity.ok(ApiResponse.ok(cart));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CartDTO>> saveOrHoldCart(@RequestBody CartSaveRequest request) {
        CartDTO saved = cartService.saveOrHoldCart(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Cart saved successfully", saved));
    }

    @PostMapping("/{id}/hold")
    public ResponseEntity<ApiResponse<CartDTO>> holdCart(
            @PathVariable Long id,
            @RequestParam(required = false) String notes) {
        CartDTO held = cartService.holdCart(id, notes);
        return ResponseEntity.ok(ApiResponse.ok("Cart put on hold successfully", held));
    }

    @PostMapping("/{id}/recall")
    public ResponseEntity<ApiResponse<CartDTO>> recallCart(@PathVariable Long id) {
        CartDTO recalled = cartService.recallCart(id);
        return ResponseEntity.ok(ApiResponse.ok("Cart recalled successfully", recalled));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCart(@PathVariable Long id) {
        cartService.deleteCart(id);
        return ResponseEntity.ok(ApiResponse.ok("Cart deleted successfully", null));
    }
}
