package com.RevHire.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class JobRequestDTO {

    private String title;
    private String description;
    private Integer experienceRequired;
    private String educationRequired;
    private String location;
    private BigDecimal salaryMin;
    private BigDecimal salaryMax;
    private String jobType;
    private Integer openings;
    private String status;
    private Boolean active;

}