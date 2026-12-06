
package com.smartexam.catalogue.dto.response;

import java.time.LocalDate;

public record AcademicYearResponse(

        Long id,
        String code,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        Boolean active

) {
}
