package com.vibolSEN.inventory_mgt_system.controller;

import com.vibolSEN.inventory_mgt_system.dto.ApiResponse;
import com.vibolSEN.inventory_mgt_system.dto.CheckoutRequest;
import com.vibolSEN.inventory_mgt_system.dto.SaleDTO;
import com.vibolSEN.inventory_mgt_system.model.enums.PaymentStatus;
import com.vibolSEN.inventory_mgt_system.service.SaleService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SaleController {

    private final SaleService saleService;

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<SaleDTO>> checkout(@RequestBody CheckoutRequest request) {
        SaleDTO sale = saleService.processCheckout(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Sale checkout processed successfully", sale));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SaleDTO>>> getSales(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        List<SaleDTO> list = saleService.searchSales(query, status, start, end);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SaleDTO>> getSaleById(@PathVariable Long id) {
        SaleDTO sale = saleService.getSaleById(id);
        return ResponseEntity.ok(ApiResponse.ok(sale));
    }

    @GetMapping("/receipt/{saleNumber}")
    public ResponseEntity<ApiResponse<SaleDTO>> getSaleByNumber(@PathVariable String saleNumber) {
        SaleDTO sale = saleService.getSaleBySaleNumber(saleNumber);
        return ResponseEntity.ok(ApiResponse.ok(sale));
    }
}
