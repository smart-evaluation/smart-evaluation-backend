
package com.smartexam.catalogue.service;

import com.smartexam.catalogue.dto.request.CreateStreamRequest;
import com.smartexam.catalogue.dto.response.StreamResponse;

import java.util.List;

public interface StreamService {

    StreamResponse createStream(CreateStreamRequest request);

    List<StreamResponse> getStreamsByExamLevel(Long examLevelId);

    StreamResponse getStreamById(Long id);

    StreamResponse updateStream(
            Long id,
            CreateStreamRequest request
    );

    void activateStream(Long id);

    void deactivateStream(Long id);
}
