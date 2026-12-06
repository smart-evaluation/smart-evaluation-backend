
package com.smartexam.catalogue.service;

import com.smartexam.catalogue.dto.request.ClassSessionRequest;
import com.smartexam.catalogue.dto.response.ClassSessionResponse;

import java.util.List;

public interface ClassSessionService {

    List<ClassSessionResponse> getAll();

    List<ClassSessionResponse> getActive();

    ClassSessionResponse getById(Long id);

    ClassSessionResponse create(ClassSessionRequest request);

    ClassSessionResponse update(
            Long id,
            ClassSessionRequest request
    );

    ClassSessionResponse updateStatus(
            Long id,
            boolean active
    );
}
