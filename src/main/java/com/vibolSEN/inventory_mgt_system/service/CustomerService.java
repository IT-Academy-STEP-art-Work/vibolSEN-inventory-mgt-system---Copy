package com.vibolSEN.inventory_mgt_system.service;

import com.vibolSEN.inventory_mgt_system.dto.CustomerDTO;
import com.vibolSEN.inventory_mgt_system.dto.CustomerRequest;
import com.vibolSEN.inventory_mgt_system.exception.InvalidOperationException;
import com.vibolSEN.inventory_mgt_system.exception.ResourceNotFoundException;
import com.vibolSEN.inventory_mgt_system.model.Customer;
import com.vibolSEN.inventory_mgt_system.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    public List<CustomerDTO> searchCustomers(String query) {
        String cleanQuery = (query != null && !query.trim().isEmpty()) ? query.trim() : null;
        return customerRepository.searchCustomers(cleanQuery).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<CustomerDTO> getAllCustomers() {
        return customerRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public CustomerDTO getCustomerById(Long id) {
        return toDTO(findEntityById(id));
    }

    public Customer findEntityById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + id));
    }

    @Transactional
    public CustomerDTO createCustomer(CustomerRequest request) {
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new InvalidOperationException("Customer name is required.");
        }

        if (request.getPhone() != null && !request.getPhone().trim().isEmpty()) {
            if (customerRepository.existsByPhone(request.getPhone().trim())) {
                throw new InvalidOperationException("Customer with phone number '" + request.getPhone() + "' already exists.");
            }
        }

        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            if (customerRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
                throw new InvalidOperationException("Customer with email '" + request.getEmail() + "' already exists.");
            }
        }

        Customer customer = Customer.builder()
                .name(request.getName().trim())
                .phone(request.getPhone() != null && !request.getPhone().trim().isEmpty() ? request.getPhone().trim() : null)
                .email(request.getEmail() != null && !request.getEmail().trim().isEmpty() ? request.getEmail().trim() : null)
                .address(request.getAddress() != null ? request.getAddress().trim() : null)
                .loyaltyPoints(0)
                .totalSpent(BigDecimal.ZERO)
                .notes(request.getNotes())
                .build();

        return toDTO(customerRepository.save(customer));
    }

    @Transactional
    public CustomerDTO updateCustomer(Long id, CustomerRequest request) {
        Customer customer = findEntityById(id);

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            customer.setName(request.getName().trim());
        }

        if (request.getPhone() != null && !request.getPhone().trim().isEmpty()) {
            if (!request.getPhone().trim().equals(customer.getPhone()) && customerRepository.existsByPhone(request.getPhone().trim())) {
                throw new InvalidOperationException("Customer with phone number '" + request.getPhone() + "' already exists.");
            }
            customer.setPhone(request.getPhone().trim());
        }

        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            if (!request.getEmail().trim().equalsIgnoreCase(customer.getEmail()) && customerRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
                throw new InvalidOperationException("Customer with email '" + request.getEmail() + "' already exists.");
            }
            customer.setEmail(request.getEmail().trim());
        }

        if (request.getAddress() != null) customer.setAddress(request.getAddress().trim());
        if (request.getNotes() != null) customer.setNotes(request.getNotes());

        return toDTO(customerRepository.save(customer));
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = findEntityById(id);
        customerRepository.delete(customer);
    }

    public CustomerDTO toDTO(Customer c) {
        return CustomerDTO.builder()
                .id(c.getId())
                .name(c.getName())
                .phone(c.getPhone())
                .email(c.getEmail())
                .address(c.getAddress())
                .loyaltyPoints(c.getLoyaltyPoints())
                .totalSpent(c.getTotalSpent())
                .notes(c.getNotes())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }
}
