package com.vibolSEN.inventory_mgt_system.service;

import com.vibolSEN.inventory_mgt_system.dto.*;
import com.vibolSEN.inventory_mgt_system.exception.InvalidOperationException;
import com.vibolSEN.inventory_mgt_system.exception.ResourceNotFoundException;
import com.vibolSEN.inventory_mgt_system.model.Product;
import com.vibolSEN.inventory_mgt_system.model.Shipment;
import com.vibolSEN.inventory_mgt_system.model.ShipmentItem;
import com.vibolSEN.inventory_mgt_system.model.Supplier;
import com.vibolSEN.inventory_mgt_system.model.enums.ShipmentStatus;
import com.vibolSEN.inventory_mgt_system.repository.ProductRepository;
import com.vibolSEN.inventory_mgt_system.repository.ShipmentRepository;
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
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final SupplierService supplierService;
    private final ProductRepository productRepository;
    private final StockService stockService;

    public List<ShipmentDTO> searchShipments(ShipmentStatus status, Long supplierId, String query) {
        String cleanQuery = (query != null && !query.trim().isEmpty()) ? query.trim() : null;
        return shipmentRepository.searchShipments(status, supplierId, cleanQuery).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public ShipmentDTO getShipmentById(Long id) {
        Shipment shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with ID: " + id));
        return toDTO(shipment);
    }

    @Transactional
    public ShipmentDTO createShipment(ShipmentCreateRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new InvalidOperationException("Shipment must contain at least one item.");
        }

        Supplier supplier = supplierService.findEntityById(request.getSupplierId());

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        String shipmentNumber = "SHP-" + timestamp + "-" + randomSuffix;

        Shipment shipment = Shipment.builder()
                .shipmentNumber(shipmentNumber)
                .supplier(supplier)
                .trackingNumber(request.getTrackingNumber())
                .expectedDate(request.getExpectedDate())
                .notes(request.getNotes())
                .status(ShipmentStatus.PENDING)
                .build();

        BigDecimal totalCost = BigDecimal.ZERO;

        for (ShipmentItemRequest itemReq : request.getItems()) {
            if (itemReq.getOrderedQuantity() == null || itemReq.getOrderedQuantity() <= 0) {
                throw new InvalidOperationException("Ordered quantity must be greater than zero.");
            }

            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + itemReq.getProductId()));

            BigDecimal unitCost = itemReq.getUnitCost() != null ? itemReq.getUnitCost() : product.getCostPrice();
            BigDecimal itemTotalCost = unitCost.multiply(BigDecimal.valueOf(itemReq.getOrderedQuantity()));
            totalCost = totalCost.add(itemTotalCost);

            ShipmentItem item = ShipmentItem.builder()
                    .product(product)
                    .orderedQuantity(itemReq.getOrderedQuantity())
                    .receivedQuantity(0)
                    .damagedQuantity(0)
                    .unitCost(unitCost)
                    .itemStatus(ShipmentStatus.PENDING)
                    .notes(itemReq.getNotes())
                    .build();

            shipment.addItem(item);
        }

        shipment.setTotalCost(totalCost);
        Shipment saved = shipmentRepository.save(shipment);
        return toDTO(saved);
    }

    /**
     * Dedicated Delivery Check-In Workflow:
     * Inspects delivered goods, records received/damaged quantities, marks status,
     * updates cost price, and increments product stock in real time.
     */
    @Transactional
    public ShipmentDTO checkInDelivery(Long shipmentId, ShipmentCheckInRequest request) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with ID: " + shipmentId));

        if (shipment.getStatus() == ShipmentStatus.FULLY_RECEIVED) {
            throw new InvalidOperationException("This shipment has already been fully checked in.");
        }

        boolean hasDamages = false;
        boolean allFullyReceived = true;
        boolean hasAnyReceived = false;

        for (ShipmentCheckInItemRequest itemReq : request.getItems()) {
            ShipmentItem item = shipment.getItems().stream()
                    .filter(i -> i.getId().equals(itemReq.getItemId()))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Shipment item not found with ID: " + itemReq.getItemId()));

            int receivedQty = itemReq.getReceivedQuantity() != null ? itemReq.getReceivedQuantity() : 0;
            int damagedQty = itemReq.getDamagedQuantity() != null ? itemReq.getDamagedQuantity() : 0;

            if (receivedQty < 0 || damagedQty < 0) {
                throw new InvalidOperationException("Quantities cannot be negative.");
            }

            item.setReceivedQuantity(receivedQty);
            item.setDamagedQuantity(damagedQty);
            if (itemReq.getNotes() != null) {
                item.setNotes(itemReq.getNotes());
            }

            Product product = item.getProduct();

            // Update cost price if new unit cost is provided
            if (itemReq.getUnitCost() != null && itemReq.getUnitCost().compareTo(BigDecimal.ZERO) > 0) {
                item.setUnitCost(itemReq.getUnitCost());
                product.setCostPrice(itemReq.getUnitCost());
                productRepository.save(product);
            }

            // Real-Time Stock Increment for good received units
            if (receivedQty > 0) {
                hasAnyReceived = true;
                stockService.incrementStock(
                        product,
                        receivedQty,
                        "SHIPMENT_RECEIVING",
                        shipment.getShipmentNumber(),
                        "Delivery Check-In: " + shipment.getShipmentNumber() + " (" + receivedQty + "x " + product.getName() + ")"
                );
            }

            // Audit record for damaged goods
            if (damagedQty > 0) {
                hasDamages = true;
                stockService.recordDamagedStock(
                        product,
                        damagedQty,
                        "SHIPMENT_DAMAGE",
                        shipment.getShipmentNumber(),
                        "Damaged during delivery for " + shipment.getShipmentNumber() + " (" + damagedQty + " damaged)"
                );
            }

            // Determine item status
            if (damagedQty > 0) {
                item.setItemStatus(ShipmentStatus.DAMAGED);
                allFullyReceived = false;
            } else if (receivedQty >= item.getOrderedQuantity()) {
                item.setItemStatus(ShipmentStatus.FULLY_RECEIVED);
            } else if (receivedQty > 0) {
                item.setItemStatus(ShipmentStatus.PARTIALLY_RECEIVED);
                allFullyReceived = false;
            } else {
                item.setItemStatus(ShipmentStatus.PENDING);
                allFullyReceived = false;
            }
        }

        // Determine overall shipment status
        if (hasDamages) {
            shipment.setStatus(ShipmentStatus.DAMAGED);
        } else if (allFullyReceived && hasAnyReceived) {
            shipment.setStatus(ShipmentStatus.FULLY_RECEIVED);
        } else if (hasAnyReceived) {
            shipment.setStatus(ShipmentStatus.PARTIALLY_RECEIVED);
        }

        if (request.getNotes() != null && !request.getNotes().trim().isEmpty()) {
            shipment.setNotes(shipment.getNotes() != null ? 
                    (shipment.getNotes() + " | " + request.getNotes()) : request.getNotes());
        }

        shipment.setReceivedDate(LocalDateTime.now());
        Shipment updated = shipmentRepository.save(shipment);
        return toDTO(updated);
    }

    public ShipmentDTO toDTO(Shipment s) {
        int totalOrdered = 0;
        int totalReceived = 0;
        int totalDamaged = 0;

        List<ShipmentItemDTO> items = s.getItems().stream().map(i -> {
            return ShipmentItemDTO.builder()
                    .id(i.getId())
                    .productId(i.getProduct().getId())
                    .productName(i.getProduct().getName())
                    .productSku(i.getProduct().getSku())
                    .orderedQuantity(i.getOrderedQuantity())
                    .receivedQuantity(i.getReceivedQuantity())
                    .damagedQuantity(i.getDamagedQuantity())
                    .unitCost(i.getUnitCost())
                    .itemStatus(i.getItemStatus())
                    .notes(i.getNotes())
                    .build();
        }).collect(Collectors.toList());

        for (ShipmentItem i : s.getItems()) {
            totalOrdered += (i.getOrderedQuantity() != null ? i.getOrderedQuantity() : 0);
            totalReceived += (i.getReceivedQuantity() != null ? i.getReceivedQuantity() : 0);
            totalDamaged += (i.getDamagedQuantity() != null ? i.getDamagedQuantity() : 0);
        }

        return ShipmentDTO.builder()
                .id(s.getId())
                .shipmentNumber(s.getShipmentNumber())
                .supplierId(s.getSupplier().getId())
                .supplierName(s.getSupplier().getName())
                .trackingNumber(s.getTrackingNumber())
                .status(s.getStatus())
                .totalCost(s.getTotalCost())
                .expectedDate(s.getExpectedDate())
                .receivedDate(s.getReceivedDate())
                .notes(s.getNotes())
                .totalOrderedQuantity(totalOrdered)
                .totalReceivedQuantity(totalReceived)
                .totalDamagedQuantity(totalDamaged)
                .items(items)
                .createdAt(s.getCreatedAt())
                .build();
    }
}
