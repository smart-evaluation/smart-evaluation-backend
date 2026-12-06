
package com.smartexam.catalogue.dto.response;

public record ClassSessionResponse(
        Long id,
        String name,
        Integer startClass,
        Integer endClass,
        Integer displayOrder,
        Boolean active
) {}
