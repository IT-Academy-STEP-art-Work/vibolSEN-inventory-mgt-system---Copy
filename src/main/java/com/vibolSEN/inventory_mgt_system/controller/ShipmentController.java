package com.vibolSEN.inventory_mgt_system.controller;

import com.vibolSEN.inventory_mgt_system.dto.*;
import com.vibolSEN.inventory_mgt_system.model.enums.ShipmentStatus;
import com.vibolSEN.inventory_mgt_system.service.ShipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ShipmentController {

    private final ShipmentService shipmentService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ShipmentDTO>>> getShipments(
            @RequestParam(required = false) ShipmentStatus status,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String query) {
        List<ShipmentDTO> list = shipmentService.searchShipments(status, supplierId, query);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShipmentDTO>> getShipmentById(@PathVariable Long id) {
        ShipmentDTO dto = shipmentService.getShipmentById(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ShipmentDTO>> createShipment(@RequestBody ShipmentCreateRequest request) {
        ShipmentDTO created = shipmentService.createShipment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Shipment purchase order created successfully", created));
    }

    @PostMapping("/{id}/check-in")
    public ResponseEntity<ApiResponse<ShipmentDTO>> checkInDelivery(
            @PathVariable Long id,
            @RequestBody ShipmentCheckInRequest request) {
        ShipmentDTO updated = shipmentService.checkInDelivery(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Shipment delivery checked in and stock updated successfully", updated));
    }
}
