package com.springboot.online_exam_portal.resultAnalysis.repository;

import com.springboot.online_exam_portal.resultAnalysis.entity.ReviewRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRequestRepository extends JpaRepository<ReviewRequest, Long> {
    List<ReviewRequest> findAllByOrderByCreatedAtDesc();
    List<ReviewRequest> findByStatusOrderByCreatedAtDesc(ReviewRequest.Status status);
    List<ReviewRequest> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<ReviewRequest> findFirstByResultIdAndStatus(Long resultId, ReviewRequest.Status status);
}
