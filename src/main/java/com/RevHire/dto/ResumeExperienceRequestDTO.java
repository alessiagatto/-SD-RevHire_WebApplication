package com.RevHire.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResumeExperienceRequestDTO {

    private String companyName;
    private String role;
    private Integer years;
    private String description;

}