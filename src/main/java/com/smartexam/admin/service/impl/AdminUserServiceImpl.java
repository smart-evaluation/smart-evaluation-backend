
package com.smartexam.admin.service.impl;

import com.smartexam.admin.dto.AdminUserResponse;
import com.smartexam.admin.dto.CreateAdminRequest;
import com.smartexam.admin.dto.UpdateAdminRequest;
import com.smartexam.admin.service.AdminUserService;
import com.smartexam.user.entity.Role;
import com.smartexam.user.entity.User;
import com.smartexam.user.repository.RoleRepository;
import com.smartexam.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private static final String ADMIN_ROLE = "ROLE_ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public AdminUserResponse createAdmin(CreateAdminRequest request) {

        String fullName = request.fullName().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String mobile = request.mobile().trim();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Email is already registered"
            );
        }

        if (userRepository.existsByMobile(mobile)) {
            throw new IllegalArgumentException(
                    "Mobile number is already registered"
            );
        }

        Role adminRole = roleRepository.findByName(ADMIN_ROLE)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Default ADMIN role not found"
                        )
                );

        User admin = User.builder()
                .fullName(fullName)
                .email(email)
                .mobile(mobile)
                .passwordHash(
                        passwordEncoder.encode(request.password())
                )
                .enabled(true)
                .accountNonLocked(true)
                .roles(Set.of(adminRole))
                .build();

        User savedAdmin = userRepository.save(admin);

        return toResponse(savedAdmin);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllAdmins() {

        return userRepository
                .findStudentsByRole(ADMIN_ROLE, Pageable.unpaged())
                .getContent()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserResponse getAdminById(Long id) {

        User admin = findAdminById(id);

        return toResponse(admin);
    }

    @Override
    @Transactional
    public AdminUserResponse updateAdmin(
            Long id,
            UpdateAdminRequest request
    ) {

        User admin = findAdminById(id);

        String fullName = request.fullName().trim();
        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);
        String mobile = request.mobile().trim();

        userRepository.findByEmail(email)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "Email is already registered"
                    );
                });

        userRepository.findByMobile(mobile)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "Mobile number is already registered"
                    );
                });

        admin.setFullName(fullName);
        admin.setEmail(email);
        admin.setMobile(mobile);

        User updatedAdmin = userRepository.save(admin);

        return toResponse(updatedAdmin);
    }

    @Override
    @Transactional
    public AdminUserResponse updateAdminStatus(
            Long id,
            Boolean enabled
    ) {

        if (enabled == null) {
            throw new IllegalArgumentException(
                    "Enabled status is required"
            );
        }

        User admin = findAdminById(id);

        admin.setEnabled(enabled);

        User updatedAdmin = userRepository.save(admin);

        return toResponse(updatedAdmin);
    }

    @Override
    @Transactional
    public void deleteAdmin(Long id) {

        User admin = findAdminById(id);

        // Soft delete: deactivate account and preserve history.
        admin.setEnabled(false);

        userRepository.save(admin);
    }

    private User findAdminById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Admin user not found"
                        )
                );

        boolean isAdmin = user.getRoles()
                .stream()
                .anyMatch(role ->
                        ADMIN_ROLE.equals(role.getName())
                );

        if (!isAdmin) {
            throw new IllegalArgumentException(
                    "The specified user is not an Admin"
            );
        }

        return user;
    }

    private AdminUserResponse toResponse(User user) {

        Set<String> roles = user.getRoles()
                .stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        return new AdminUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getMobile(),
                roles,
                user.getEnabled(),
                user.getCreatedAt()
        );
    }
}
