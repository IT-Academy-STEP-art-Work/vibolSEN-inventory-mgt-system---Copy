package com.vibolSEN.inventory_mgt_system.service;

import com.vibolSEN.inventory_mgt_system.dto.UserDTO;
import com.vibolSEN.inventory_mgt_system.dto.UserRequest;
import com.vibolSEN.inventory_mgt_system.exception.InvalidOperationException;
import com.vibolSEN.inventory_mgt_system.exception.ResourceNotFoundException;
import com.vibolSEN.inventory_mgt_system.model.User;
import com.vibolSEN.inventory_mgt_system.model.enums.Role;
import com.vibolSEN.inventory_mgt_system.model.enums.UserStatus;
import com.vibolSEN.inventory_mgt_system.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public List<UserDTO> searchUsers(Role role, UserStatus status, String query) {
        String cleanQuery = (query != null && !query.trim().isEmpty()) ? query.trim() : null;
        return userRepository.searchUsers(role, status, cleanQuery).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<UserDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public UserDTO getUserById(Long id) {
        return toDTO(findEntityById(id));
    }

    public User findEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
    }

    @Transactional
    public UserDTO createUser(UserRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            throw new InvalidOperationException("Username is required.");
        }
        if (request.getFullName() == null || request.getFullName().trim().isEmpty()) {
            throw new InvalidOperationException("Full name is required.");
        }
        if (userRepository.existsByUsernameIgnoreCase(request.getUsername().trim())) {
            throw new InvalidOperationException("Username '" + request.getUsername() + "' is already taken.");
        }
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            if (userRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
                throw new InvalidOperationException("Email '" + request.getEmail() + "' is already registered.");
            }
        }

        User user = User.builder()
                .username(request.getUsername().trim().toLowerCase())
                .password(request.getPassword() != null && !request.getPassword().trim().isEmpty() ? request.getPassword() : "123456")
                .fullName(request.getFullName().trim())
                .email(request.getEmail() != null && !request.getEmail().trim().isEmpty() ? request.getEmail().trim() : null)
                .phone(request.getPhone() != null ? request.getPhone().trim() : null)
                .role(request.getRole() != null ? request.getRole() : Role.CASHIER)
                .status(request.getStatus() != null ? request.getStatus() : UserStatus.ACTIVE)
                .build();

        return toDTO(userRepository.save(user));
    }

    @Transactional
    public UserDTO updateUser(Long id, UserRequest request) {
        User user = findEntityById(id);

        if (request.getUsername() != null && !request.getUsername().trim().equalsIgnoreCase(user.getUsername())) {
            if (userRepository.existsByUsernameIgnoreCase(request.getUsername().trim())) {
                throw new InvalidOperationException("Username '" + request.getUsername() + "' is already taken.");
            }
            user.setUsername(request.getUsername().trim().toLowerCase());
        }

        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            if (!request.getEmail().trim().equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
                throw new InvalidOperationException("Email '" + request.getEmail() + "' is already registered.");
            }
            user.setEmail(request.getEmail().trim());
        }

        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            user.setPassword(request.getPassword());
        }

        if (request.getFullName() != null) user.setFullName(request.getFullName().trim());
        if (request.getPhone() != null) user.setPhone(request.getPhone().trim());
        if (request.getRole() != null) user.setRole(request.getRole());
        if (request.getStatus() != null) user.setStatus(request.getStatus());

        return toDTO(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = findEntityById(id);
        user.setStatus(UserStatus.INACTIVE);
        userRepository.save(user);
    }

    public UserDTO toDTO(User u) {
        return UserDTO.builder()
                .id(u.getId())
                .username(u.getUsername())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .phone(u.getPhone())
                .role(u.getRole())
                .status(u.getStatus())
                .createdAt(u.getCreatedAt())
                .updatedAt(u.getUpdatedAt())
                .build();
    }
}
