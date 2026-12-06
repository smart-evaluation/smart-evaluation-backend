
package com.smartexam.catalogue.service;

import com.smartexam.catalogue.dto.request.CreateAcademicYearRequest;
import com.smartexam.catalogue.dto.response.AcademicYearResponse;

import java.util.List;

public interface AcademicYearService {

    AcademicYearResponse createAcademicYear(
            CreateAcademicYearRequest request
    );

    List<AcademicYearResponse> getAllAcademicYears();

    List<AcademicYearResponse> getActiveAcademicYears();

    AcademicYearResponse getAcademicYearById(Long id);
}
