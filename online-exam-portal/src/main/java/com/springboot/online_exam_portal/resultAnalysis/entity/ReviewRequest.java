package com.springboot.online_exam_portal.resultAnalysis.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Entity
@Table(name = "review_requests")
@Getter
@Setter
@ToString
public class ReviewRequest {

    public enum Status { PENDING, RESOLVED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long resultId;

    @Column(nullable = false)
    private Long examId;

    @Column(nullable = false)
    private Long userId;

    @Column(length = 2000, nullable = false)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(length = 16, nullable = false)
    private Status status = Status.PENDING;

    private Double oldScore;
    private Double newScore;
    private String oldGrade;
    private String newGrade;

    @Column(length = 2000)
    private String response;

    private Long resolvedBy;

    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
}
