
package com.smartexam.catalogue.dto.response;

public record AcademicGroupResponse(

        Long id,

        Long classSessionId,

        String classSessionName,

        String name,

        String code,

        Integer displayOrder,

        Boolean active

) {
}
