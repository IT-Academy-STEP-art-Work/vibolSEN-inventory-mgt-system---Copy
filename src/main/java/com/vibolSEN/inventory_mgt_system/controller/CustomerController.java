package com.vibolSEN.inventory_mgt_system.controller;

import com.vibolSEN.inventory_mgt_system.dto.ApiResponse;
import com.vibolSEN.inventory_mgt_system.dto.CustomerDTO;
import com.vibolSEN.inventory_mgt_system.dto.CustomerRequest;
import com.vibolSEN.inventory_mgt_system.dto.SaleDTO;
import com.vibolSEN.inventory_mgt_system.service.CustomerService;
import com.vibolSEN.inventory_mgt_system.service.SaleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CustomerController {

    private final CustomerService customerService;
    private final SaleService saleService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerDTO>>> getCustomers(
            @RequestParam(required = false) String query) {
        List<CustomerDTO> list = customerService.searchCustomers(query);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerDTO>> getCustomerById(@PathVariable Long id) {
        CustomerDTO customer = customerService.getCustomerById(id);
        return ResponseEntity.ok(ApiResponse.ok(customer));
    }

    @GetMapping("/{id}/sales")
    public ResponseEntity<ApiResponse<List<SaleDTO>>> getCustomerSalesHistory(@PathVariable Long id) {
        List<SaleDTO> history = saleService.getSalesByCustomerId(id);
        return ResponseEntity.ok(ApiResponse.ok("Customer purchase history retrieved", history));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CustomerDTO>> createCustomer(@RequestBody CustomerRequest request) {
        CustomerDTO created = customerService.createCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Customer created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerDTO>> updateCustomer(
            @PathVariable Long id,
            @RequestBody CustomerRequest request) {
        CustomerDTO updated = customerService.updateCustomer(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Customer updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCustomer(@PathVariable Long id) {
        customerService.deleteCustomer(id);
        return ResponseEntity.ok(ApiResponse.ok("Customer deleted successfully", null));
    }
}
