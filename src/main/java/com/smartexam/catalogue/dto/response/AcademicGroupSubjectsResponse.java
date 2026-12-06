
package com.smartexam.catalogue.dto.response;

import java.util.List;

public record AcademicGroupSubjectsResponse(
        Long academicGroupId,
        String academicGroupName,
        List<SubjectMappingItemResponse> subjects
) {
}
