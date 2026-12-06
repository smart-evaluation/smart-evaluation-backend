
package com.smartexam.catalogue.dto.request;

import java.util.List;

public record AcademicGroupSubjectsRequest(
        List<Long> subjectIds
) {
}
