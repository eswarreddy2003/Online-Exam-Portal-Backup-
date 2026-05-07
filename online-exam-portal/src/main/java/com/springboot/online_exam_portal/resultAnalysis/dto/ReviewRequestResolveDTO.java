package com.springboot.online_exam_portal.resultAnalysis.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewRequestResolveDTO {
    private Double newScore;
    private String newGrade;
    private String response;
}
