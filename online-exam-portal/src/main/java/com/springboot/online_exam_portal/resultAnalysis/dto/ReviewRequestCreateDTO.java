package com.springboot.online_exam_portal.resultAnalysis.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewRequestCreateDTO {
    private Long resultId;
    private String reason;
}
