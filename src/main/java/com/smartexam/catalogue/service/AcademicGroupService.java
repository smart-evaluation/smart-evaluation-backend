
package com.smartexam.catalogue.service;

import com.smartexam.catalogue.dto.request.AcademicGroupRequest;
import com.smartexam.catalogue.dto.request.AcademicGroupSubjectsRequest;
import com.smartexam.catalogue.dto.response.AcademicGroupResponse;
import com.smartexam.catalogue.dto.response.AcademicGroupSubjectsResponse;

import java.util.List;

public interface AcademicGroupService {

    List<AcademicGroupResponse> getActiveAcademicGroups();

    List<AcademicGroupResponse>
    getActiveAcademicGroupsByClassSession(Long classSessionId);

    AcademicGroupResponse create(AcademicGroupRequest request);

    AcademicGroupResponse update(
            Long id,
            AcademicGroupRequest request
    );

    AcademicGroupResponse updateStatus(
            Long id,
            boolean active
    );

    AcademicGroupSubjectsResponse assignSubjects(
            Long academicGroupId,
            AcademicGroupSubjectsRequest request
    );

    AcademicGroupSubjectsResponse getSubjectsByAcademicGroup(
            Long academicGroupId
    );
}
