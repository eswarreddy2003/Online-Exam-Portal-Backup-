package com.springboot.online_exam_portal.resultAnalysis.service;

import com.springboot.online_exam_portal.resultAnalysis.dto.*;

import java.util.List;

public interface ReviewRequestService {
    ReviewRequestResponseDTO createRequest(Long studentUserId, ReviewRequestCreateDTO dto);
    List<ReviewRequestResponseDTO> listAll();
    List<ReviewRequestResponseDTO> listByStatus(String status);
    List<ReviewRequestResponseDTO> listForUser(Long userId);
    ReviewRequestResponseDTO resolve(Long requestId, Long resolverUserId, ReviewRequestResolveDTO dto);
}
