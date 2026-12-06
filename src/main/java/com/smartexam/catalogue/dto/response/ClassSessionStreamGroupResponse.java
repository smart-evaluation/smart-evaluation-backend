
package com.smartexam.catalogue.dto.response;

public record ClassSessionStreamGroupResponse(

        Long id,

        Long classSessionId,
        String classSessionName,

        Long streamId,
        String streamName,
        String streamCode,

        Long academicGroupId,
        String academicGroupName,

        Boolean active

) {
}
