
package com.smartexam.catalogue.service.impl;

import com.smartexam.catalogue.dto.request.CreateStreamRequest;
import com.smartexam.catalogue.dto.response.StreamResponse;
import com.smartexam.catalogue.entity.ExamLevel;
import com.smartexam.catalogue.entity.Stream;
import com.smartexam.catalogue.exception.DuplicateResourceException;
import com.smartexam.catalogue.exception.ResourceNotFoundException;
import com.smartexam.catalogue.repository.ExamLevelRepository;
import com.smartexam.catalogue.repository.StreamRepository;
import com.smartexam.catalogue.service.StreamService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class StreamServiceImpl implements StreamService {

    private final StreamRepository streamRepository;
    private final ExamLevelRepository examLevelRepository;

    public StreamServiceImpl(
            StreamRepository streamRepository,
            ExamLevelRepository examLevelRepository) {

        this.streamRepository = streamRepository;
        this.examLevelRepository = examLevelRepository;
    }

    @Override
    public StreamResponse createStream(CreateStreamRequest request) {

        ExamLevel examLevel = examLevelRepository
                .findById(request.examLevelId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam level not found: " + request.examLevelId()
                ));

        String code = request.code().trim().toUpperCase();

        if (streamRepository.existsByExamLevelIdAndCode(
                request.examLevelId(), code)) {

            throw new DuplicateResourceException(
                    "Stream code already exists: " + code
            );
        }

        Stream stream = Stream.builder()
                .examLevel(examLevel)
                .name(request.name().trim())
                .code(code)
                .description(request.description())
                .displayOrder(
                        request.displayOrder() == null
                                ? 0
                                : request.displayOrder()
                )
                .active(true)
                .build();

        return map(streamRepository.save(stream));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StreamResponse> getStreamsByExamLevel(
            Long examLevelId) {

        if (!examLevelRepository.existsById(examLevelId)) {
            throw new ResourceNotFoundException(
                    "Exam level not found: " + examLevelId
            );
        }

        return streamRepository
                .findByExamLevelIdOrderByDisplayOrderAsc(examLevelId)
                .stream()
                .map(this::map)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StreamResponse getStreamById(Long id) {

        Stream stream = streamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stream not found: " + id
                ));

        return map(stream);
    }

    @Override
    public StreamResponse updateStream(
            Long id,
            CreateStreamRequest request) {

        Stream stream = streamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stream not found: " + id
                ));

        if (!stream.getExamLevel().getId()
                .equals(request.examLevelId())) {

            throw new IllegalArgumentException(
                    "Stream cannot be moved to another exam level"
            );
        }

        String code = request.code().trim().toUpperCase();

        boolean duplicateCode =
                streamRepository.existsByExamLevelIdAndCode(
                        request.examLevelId(), code
                );

        if (duplicateCode && !stream.getCode().equals(code)) {
            throw new DuplicateResourceException(
                    "Stream code already exists: " + code
            );
        }

        stream.setName(request.name().trim());
        stream.setCode(code);
        stream.setDescription(request.description());
        stream.setDisplayOrder(
                request.displayOrder() == null
                        ? 0
                        : request.displayOrder()
        );

        return map(streamRepository.save(stream));
    }

    @Override
    public void activateStream(Long id) {

        Stream stream = streamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stream not found: " + id
                ));

        stream.setActive(true);
        streamRepository.save(stream);
    }

    @Override
    public void deactivateStream(Long id) {

        Stream stream = streamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stream not found: " + id
                ));

        stream.setActive(false);
        streamRepository.save(stream);
    }

    private StreamResponse map(Stream stream) {

        return new StreamResponse(
                stream.getId(),
                stream.getExamLevel().getId(),
                stream.getExamLevel().getName(),
                stream.getName(),
                stream.getCode(),
                stream.getDescription(),
                stream.getActive(),
                stream.getDisplayOrder(),
                stream.getCreatedAt()
        );
    }
}
