package com.smartexam.user.service;

import com.smartexam.admin.dto.StudentActivityResponse;
import com.smartexam.user.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    UserProfileResponse getMyProfile(String email);

    UserProfileResponse updateMyProfile(
            String email,
            UpdateUserProfileRequest request
    );

    void changePassword(
            String email,
            ChangePasswordRequest request
    );

    void deactivateMyAccount(
            String email,
            DeactivateAccountRequest request
    );

    Page<StudentListResponse> getAllStudents(Pageable pageable);

    Page<StudentListResponse> searchStudents(
            String search,
            Boolean enabled,
            Pageable pageable
    );

    StudentDetailsResponse getStudentById(Long studentId);

    void activateStudent(Long studentId);

    void deactivateStudent(Long studentId);

    StudentActivityResponse getStudentActivity(Long studentId);

    StudentDetailsResponse updateStudent(
            Long studentId,
            UpdateUserProfileRequest request
    );
}