package com.smartexam.user.service.impl;

import com.smartexam.admin.dto.StudentActivityResponse;
import com.smartexam.auth.service.RefreshTokenService;
import com.smartexam.catalogue.exception.ResourceNotFoundException;
import com.smartexam.common.exception.BusinessException;
import com.smartexam.examattempt.entity.EvaluationStatus;
import com.smartexam.examattempt.repository.ExamAttemptRepository;
import com.smartexam.user.dto.*;
import com.smartexam.user.entity.User;
import com.smartexam.user.repository.RefreshTokenRepository;
import com.smartexam.user.repository.UserRepository;
import com.smartexam.user.service.UserService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;
import java.math.BigDecimal;

@Service
public class UserServiceImpl implements UserService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final ExamAttemptRepository examAttemptRepository;

    public UserServiceImpl(RefreshTokenRepository refreshTokenRepository, UserRepository userRepository,
            PasswordEncoder passwordEncoder, RefreshTokenService refreshTokenService, ExamAttemptRepository examAttemptRepository) {
        this.refreshTokenRepository = refreshTokenRepository;

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.examAttemptRepository = examAttemptRepository;
    }
    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getMobile(),
                user.getRoles().stream()
                        .map(role -> role.getName())
                        .collect(Collectors.toSet()),
                user.getEnabled(),
                user.getCreatedAt()
        );
    }

    @Override
    @Transactional
    public UserProfileResponse updateMyProfile(
            String email,
            UpdateUserProfileRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));
        String mobile = request.mobile();
        if (mobile != null && mobile.isBlank()) {
            mobile = null;
        }
        if (mobile != null &&
                userRepository.existsByMobileAndIdNot(mobile, user.getId())) {
            throw new IllegalArgumentException(
                    "Mobile number is already registered"
            );
        }

        user.setFullName(request.fullName().trim());
        user.setMobile(mobile);
        User updatedUser = userRepository.save(user);
        return new UserProfileResponse(
                updatedUser.getId(),
                updatedUser.getFullName(),
                updatedUser.getEmail(),
                updatedUser.getMobile(),
                updatedUser.getRoles().stream()
                        .map(role -> role.getName())
                        .collect(java.util.stream.Collectors.toSet()),
                updatedUser.getEnabled(),
                updatedUser.getCreatedAt()
        );
    }

    @Override
    @Transactional
    public void changePassword(
            String email,
            ChangePasswordRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));
        // Verify current password
        if (!passwordEncoder.matches(
                request.currentPassword(),
                user.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "Current password is incorrect");
        }
        // Validate new password confirmation
        if (!request.newPassword().equals(request.confirmPassword())) {

            throw new IllegalArgumentException(
                    "New password and confirm password do not match");
        }
        // Prevent reusing the current password
        if (passwordEncoder.matches(
                request.newPassword(),
                user.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "New password must be different from current password");
        }
        // Encode and save new password
        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword()));

        userRepository.save(user);
    }
    @Transactional
    public void revokeAllForUser(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    @Override
    @Transactional
    public void deactivateMyAccount(
            String email,
            DeactivateAccountRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));
        // Verify current password
        if (!passwordEncoder.matches(
                request.currentPassword(),
                user.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "Current password is incorrect");
        }
        // Prevent repeated deactivation
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new IllegalArgumentException(
                    "Account is already deactivated");
        }
        // Disable account
        user.setEnabled(false);
        user.setAccountNonLocked(false);
        userRepository.save(user);
        // Revoke all refresh tokens
        refreshTokenService.revokeAllForUser(user.getId());
    }
    @Override
    @Transactional(readOnly = true)
    public Page<StudentListResponse> getAllStudents(Pageable pageable) {

        return userRepository
                .findStudentsByRole("ROLE_STUDENT", pageable)
                .map(user -> new StudentListResponse(
                        user.getId(),
                        user.getFullName(),
                        user.getEmail(),
                        user.getMobile(),
                        user.getEnabled(),
                        user.getCreatedAt()
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StudentListResponse> searchStudents(
            String search,
            Boolean enabled,
            Pageable pageable) {

        String searchValue = (search == null || search.isBlank())
                ? null
                : search.trim();

        return userRepository.searchStudents(
                "ROLE_STUDENT",
                searchValue,
                enabled,
                pageable
        ).map(user -> new StudentListResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getMobile(),
                user.getEnabled(),
                user.getCreatedAt()
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDetailsResponse getStudentById(Long studentId) {

        User user = userRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found"));

        boolean isStudent = user.getRoles().stream()
                .anyMatch(role ->
                        "ROLE_STUDENT".equals(role.getName()));

        if (!isStudent) {
            throw new IllegalArgumentException(
                    "The requested user is not a student");
        }

        return new StudentDetailsResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getMobile(),
                user.getRoles().stream()
                        .map(role -> role.getName())
                        .collect(java.util.stream.Collectors.toSet()),
                user.getEnabled(),
                user.getCreatedAt()
        );
    }

    @Override
    @Transactional
    public StudentDetailsResponse updateStudent(
            Long studentId,
            UpdateUserProfileRequest request
    ) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student not found with ID: " + studentId
                ));

        validateStudent(student);

        String fullName = request.fullName().trim();

        String mobile = request.mobile();

        if (mobile != null) {
            mobile = mobile.trim();

            if (mobile.isBlank()) {
                mobile = null;
            }
        }

        if (mobile != null
                && userRepository.existsByMobileAndIdNot(mobile, studentId)) {
            throw new BusinessException(
                    "Mobile number is already registered"
            );
        }

        student.setFullName(fullName);
        student.setMobile(mobile);

        User updatedStudent = userRepository.save(student);

        return new StudentDetailsResponse(
                updatedStudent.getId(),
                updatedStudent.getFullName(),
                updatedStudent.getEmail(),
                updatedStudent.getMobile(),
                updatedStudent.getRoles()
                        .stream()
                        .map(role -> role.getName().trim())
                        .collect(Collectors.toSet()),
                updatedStudent.getEnabled(),
                updatedStudent.getCreatedAt()
        );
    }


    @Override
    @Transactional
    public void activateStudent(Long studentId) {

        User user = userRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found"));

        validateStudent(user);

        user.setEnabled(true);
        user.setAccountNonLocked(true);

        userRepository.save(user);
    }

    @Override
    @Transactional
    public void deactivateStudent(Long studentId) {

        User user = userRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found"));

        validateStudent(user);

        user.setEnabled(false);
        user.setAccountNonLocked(false);

        userRepository.save(user);

        refreshTokenService.revokeAllForUser(user.getId());
    }

    private void validateStudent(User user) {

        boolean isStudent = user.getRoles().stream()
                .anyMatch(role ->
                        "ROLE_STUDENT".equals(role.getName()));

        if (!isStudent) {
            throw new IllegalArgumentException(
                    "The requested user is not a student");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public StudentActivityResponse getStudentActivity(Long studentId) {

        User user = userRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found"));

        validateStudent(user);

        Long totalAttempts =
                examAttemptRepository.countByStudentId(studentId);

        Long completedExams =
                examAttemptRepository
                        .countByStudentIdAndSubmittedAtIsNotNull(studentId);

        BigDecimal averageScorePercentage =
                examAttemptRepository.findAveragePercentageByStudentId(
                        studentId,
                        EvaluationStatus.COMPLETED
                );

        return new StudentActivityResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getEnabled(),
                user.getCreatedAt(),
                user.getLastLoginAt(),
                totalAttempts,
                completedExams,
                averageScorePercentage != null
                        ? averageScorePercentage
                        : BigDecimal.ZERO
        );
    }
}