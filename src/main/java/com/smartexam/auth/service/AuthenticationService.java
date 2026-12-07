
package com.smartexam.auth.service;

import com.smartexam.auth.dto.AuthResponse;
import com.smartexam.auth.dto.LoginRequest;
import com.smartexam.auth.dto.RefreshTokenRequest;
import com.smartexam.auth.dto.RegistrationRequest;
import com.smartexam.auth.security.JwtService;
import com.smartexam.catalogue.entity.ClassSession;
import com.smartexam.catalogue.repository.*;
import com.smartexam.user.dto.StudentDetailsResponse;
import com.smartexam.user.entity.Role;
import com.smartexam.user.entity.StudentAcademicEnrollment;
import com.smartexam.user.entity.User;
import com.smartexam.user.repository.RoleRepository;
import com.smartexam.user.repository.StudentAcademicEnrollmentRepository;
import com.smartexam.user.repository.UserRepository;
import com.smartexam.catalogue.entity.AcademicGroup;
import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private static final String STUDENT_ROLE = "ROLE_STUDENT";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final ClassSessionRepository classSessionRepository;
    private final StreamRepository streamRepository;
    private final ClassSessionExamLevelRepository classSessionExamLevelRepository;
    private final ClassSessionStreamGroupRepository
            classSessionStreamGroupRepository;
    private final StudentAcademicEnrollmentRepository studentAcademicEnrollmentRepository;

//    @Transactional
//    public AuthResponse register(RegistrationRequest request) {
//
//        String email = request.email()
//                .trim()
//                .toLowerCase(Locale.ROOT);
//
//        String mobile = request.mobile().trim();
//
//        // 1. Validate selected Class Session
//        ClassSession classSession = classSessionRepository
//                .findById(request.classSessionId())
//                .orElseThrow(() ->
//                        new IllegalArgumentException(
//                                "Invalid class session"
//                        )
//                );
//
//        if (!Boolean.TRUE.equals(classSession.getActive())) {
//            throw new IllegalArgumentException(
//                    "Selected class session is inactive"
//            );
//        }
//
//        String streamCode = request.streamCode()
//                .trim()
//                .toUpperCase();
//        // 2. Validate Stream Code
//        boolean streamAvailable =
//                classSessionExamLevelRepository
//                        .existsActiveStreamForClassSession(
//                                request.classSessionId(),
//                                streamCode
//                        );
//
//        if (!streamAvailable) {
//            throw new IllegalArgumentException(
//                    "Selected stream is not available for this class session."
//            );
//        }
//        // 3. Resolve Academic Group from Class Session + Stream
//        AcademicGroup academicGroup =
//                classSessionStreamGroupRepository
//                        .findActiveMapping(
//                                request.classSessionId(),
//                                streamCode
//                        )
//                        .map(mapping -> mapping.getAcademicGroup())
//                        .orElseThrow(() ->
//                                new IllegalArgumentException(
//                                        "No Academic Group is configured for this Class Session and Stream. Please contact the administrator."
//                                )
//                        );
//        // 4. Check duplicate email
//        if (userRepository.existsByEmail(email)) {
//            throw new IllegalArgumentException(
//                    "Email is already registered"
//            );
//        }
//
//        // 5. Check duplicate mobile
//        if (userRepository.existsByMobile(mobile)) {
//            throw new IllegalArgumentException(
//                    "Mobile number is already registered"
//            );
//        }
//
//        // 6. Find default STUDENT role
//        Role studentRole = roleRepository.findByName(STUDENT_ROLE)
//                .orElseThrow(() ->
//                        new IllegalStateException(
//                                "Default STUDENT role not found"
//                        )
//                );
//
//        // 7. Create student user
//        User user = User.builder()
//                .fullName(request.fullName().trim())
//                .email(email)
//                .mobile(mobile)
//                .passwordHash(
//                        passwordEncoder.encode(request.password())
//                )
//                .enabled(true)
//                .accountNonLocked(true)
//                .roles(java.util.Set.of(studentRole))
//                .build();
//
//        User savedUser = userRepository.save(user);
//
//        // 8. Create enrollment using Class Session + Stream
//        StudentAcademicEnrollment enrollment =
//                StudentAcademicEnrollment.builder()
//                        .student(savedUser)
//                        .academicGroup(academicGroup)
//                        .classSession(classSession)
//                        .streamCode(streamCode)
//                        .enrollmentStatus("ACTIVE")
//                        .enrolledAt(LocalDateTime.now())
//                        .build();
//
//        studentAcademicEnrollmentRepository.save(enrollment);
//        // 9. Return authentication response
//        return createAuthResponse(savedUser);
//    }


    @Transactional
    public AuthResponse register(RegistrationRequest request) {
        User savedUser = createStudent(request);
        return createAuthResponse(savedUser);
    }

    @Transactional
    public StudentDetailsResponse createStudentForAdmin(
            RegistrationRequest request) {

        User student = createStudent(request);

        return new StudentDetailsResponse(
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                student.getMobile(),
                student.getRoles()
                        .stream()
                        .map(Role::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                student.getEnabled(),
                student.getCreatedAt()
        );
    }

    private User createStudent(RegistrationRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        String mobile = request.mobile().trim();

        ClassSession classSession = classSessionRepository
                .findById(request.classSessionId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Invalid class session"
                        )
                );

        if (!Boolean.TRUE.equals(classSession.getActive())) {
            throw new IllegalArgumentException(
                    "Selected class session is inactive"
            );
        }

        String streamCode = request.streamCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        boolean streamAvailable =
                classSessionExamLevelRepository
                        .existsActiveStreamForClassSession(
                                request.classSessionId(),
                                streamCode
                        );

        if (!streamAvailable) {
            throw new IllegalArgumentException(
                    "Selected stream is not available for this class session."
            );
        }

        AcademicGroup academicGroup =
                classSessionStreamGroupRepository
                        .findActiveMapping(
                                request.classSessionId(),
                                streamCode
                        )
                        .map(mapping -> mapping.getAcademicGroup())
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "No Academic Group is configured for this Class Session and Stream. Please contact the administrator."
                                )
                        );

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

        Role studentRole = roleRepository.findByName(STUDENT_ROLE)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Default STUDENT role not found"
                        )
                );

        User user = User.builder()
                .fullName(request.fullName().trim())
                .email(email)
                .mobile(mobile)
                .passwordHash(
                        passwordEncoder.encode(request.password())
                )
                .enabled(true)
                .accountNonLocked(true)
                .roles(java.util.Set.of(studentRole))
                .build();

        User savedUser = userRepository.save(user);

        StudentAcademicEnrollment enrollment =
                StudentAcademicEnrollment.builder()
                        .student(savedUser)
                        .academicGroup(academicGroup)
                        .classSession(classSession)
                        .streamCode(streamCode)
                        .enrollmentStatus("ACTIVE")
                        .enrolledAt(LocalDateTime.now())
                        .build();

        studentAcademicEnrollmentRepository.save(enrollment);

        return savedUser;
    }


    public AuthResponse login(LoginRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                email,
                                request.password()
                        )
                );

        String authenticatedEmail =
                authentication.getName();

        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "User not found"
                        )
                );
        user.setLastLoginAt(LocalDateTime.now());

        userRepository.save(user);
        return createAuthResponse(user);
    }

    private AuthResponse createAuthResponse(User user) {

        String accessToken =
                jwtService.generateAccessToken(user);

        String refreshToken =
                refreshTokenService.createRefreshToken(user);

        List<String> roles = user.getRoles()
                .stream()
                .map(Role::getName)
                .sorted()
                .toList();

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                roles,
                jwtService.getAccessTokenExpiration() / 1000
        );
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {

        User user = refreshTokenService.validateAndRevoke(
                request.refreshToken()
        );

        if (!Boolean.TRUE.equals(user.getEnabled())
                || !Boolean.TRUE.equals(user.getAccountNonLocked())) {
            throw new IllegalArgumentException("User account is disabled or locked");
        }

        return createAuthResponse(user);
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {

        refreshTokenService.revoke(request.refreshToken());
    }
}
