package com.RevHire.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JobSeekerProfileRequestDTO {

    private String fullName;
    private String phone;
    private String location;
    private String currentEmploymentStatus;
    private Integer totalExperience;
    private Integer profileCompletion;

}