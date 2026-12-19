package com.RevHire.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResumeEducationRequestDTO {

    private String degree;
    private String institution;
    private Integer yearOfCompletion;

}