
package com.smartexam.catalogue.service;

import com.smartexam.catalogue.dto.request.ClassSessionStreamGroupRequest;
import com.smartexam.catalogue.dto.response.ClassSessionStreamGroupResponse;

import java.util.List;

public interface ClassSessionStreamGroupService {

    List<ClassSessionStreamGroupResponse> getAllMappings();

    ClassSessionStreamGroupResponse createMapping(
            ClassSessionStreamGroupRequest request
    );

    ClassSessionStreamGroupResponse updateMapping(
            Long id,
            ClassSessionStreamGroupRequest request
    );

    ClassSessionStreamGroupResponse updateMappingStatus(
            Long id,
            boolean active
    );
}
