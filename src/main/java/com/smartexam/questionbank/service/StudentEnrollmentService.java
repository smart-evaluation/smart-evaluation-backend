
package com.smartexam.questionbank.service;

import com.smartexam.questionbank.dto.request.EnrollStudentRequest;
import com.smartexam.questionbank.dto.response.StudentEnrollmentResponse;

public interface StudentEnrollmentService {

    StudentEnrollmentResponse enrollStudent(
            Long questionBankId,
            EnrollStudentRequest request
    );
}
