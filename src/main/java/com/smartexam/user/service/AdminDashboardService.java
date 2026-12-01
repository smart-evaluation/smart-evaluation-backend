
package com.smartexam.user.service;

import com.smartexam.catalogue.repository.ExamRepository;
import com.smartexam.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final ExamRepository examRepository;

    public AdminDashboardService(UserRepository userRepository, ExamRepository examRepository) {
        this.userRepository = userRepository;
        this.examRepository = examRepository;
    }

    @Transactional(readOnly = true)
    public long getTotalStudents() {
        return userRepository.countByRoles_Name("ROLE_STUDENT");
    }

    @Transactional(readOnly = true)
    public long getTotalAdmins() {

        long admins = userRepository.countByRoles_Name("ROLE_ADMIN");

        long superAdmins =
                userRepository.countByRoles_Name("ROLE_SUPER_ADMIN");

        return admins + superAdmins;
    }

    @Transactional(readOnly = true)
    public long getActiveExams() {
        return examRepository.countByActiveTrue();
    }
}
