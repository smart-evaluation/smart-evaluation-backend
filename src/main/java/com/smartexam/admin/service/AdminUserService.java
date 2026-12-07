
package com.smartexam.admin.service;

import com.smartexam.admin.dto.AdminUserResponse;
import com.smartexam.admin.dto.CreateAdminRequest;
import com.smartexam.admin.dto.UpdateAdminRequest;

import java.util.List;

public interface AdminUserService {

    // Create Admin
    AdminUserResponse createAdmin(CreateAdminRequest request);

    // Get all Admin users
    List<AdminUserResponse> getAllAdmins();

    // Get Admin by ID
    AdminUserResponse getAdminById(Long id);

    // Update Admin details
    AdminUserResponse updateAdmin(
            Long id,
            UpdateAdminRequest request
    );

    // Enable or disable Admin
    AdminUserResponse updateAdminStatus(
            Long id,
            Boolean enabled
    );

    // Delete Admin (soft delete / deactivate)
    void deleteAdmin(Long id);
}
