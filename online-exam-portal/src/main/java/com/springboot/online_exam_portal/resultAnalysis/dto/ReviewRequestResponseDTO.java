package com.springboot.online_exam_portal.resultAnalysis.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ReviewRequestResponseDTO {
    private Long id;
    private Long resultId;
    private Long examId;
    private String examTitle;
    private Long userId;
    private String username;
    private String email;
    private Double currentScore;
    private String currentGrade;
    private String reason;
    private String status;
    private Double oldScore;
    private Double newScore;
    private String oldGrade;
    private String newGrade;
    private String response;
    private Long resolvedBy;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
}
