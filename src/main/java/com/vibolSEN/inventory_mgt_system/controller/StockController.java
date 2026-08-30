package com.vibolSEN.inventory_mgt_system.controller;

import com.vibolSEN.inventory_mgt_system.dto.ApiResponse;
import com.vibolSEN.inventory_mgt_system.dto.StockAdjustmentRequest;
import com.vibolSEN.inventory_mgt_system.dto.StockTransactionDTO;
import com.vibolSEN.inventory_mgt_system.model.enums.TransactionType;
import com.vibolSEN.inventory_mgt_system.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class StockController {

    private final StockService stockService;

    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<List<StockTransactionDTO>>> getTransactions(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        List<StockTransactionDTO> list = stockService.filterTransactions(productId, type, start, end);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PostMapping("/adjust")
    public ResponseEntity<ApiResponse<StockTransactionDTO>> adjustStock(@RequestBody StockAdjustmentRequest request) {
        StockTransactionDTO result = stockService.adjustStock(request);
        return ResponseEntity.ok(ApiResponse.ok("Stock adjusted successfully", result));
    }
}
