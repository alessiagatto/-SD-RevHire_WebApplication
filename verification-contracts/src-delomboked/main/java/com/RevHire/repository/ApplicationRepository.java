package com.RevHire.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.RevHire.entity.Application;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Repository;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    Logger logger = LogManager.getLogger(ApplicationRepository.class);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null
      @       && \result.get(i).getSeeker() != null
      @       && \result.get(i).getSeeker().getUser() != null
      @       && \result.get(i).getJob() != null);
      @*/
    List<Application> findBySeekerSeekerId(Long seekerId);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null
      @       && \result.get(i).getSeeker() != null
      @       && \result.get(i).getSeeker().getUser() != null
      @       && \result.get(i).getJob() != null);
      @*/
    List<Application> findByJobJobId(Long jobId);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    Optional<Application> findByJobJobIdAndSeekerSeekerId(Long jobId, Long seekerId);

    /*@ also public behavior
      @   requires entity != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    <S extends Application> S save(S entity);

    /*@ also public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    Optional<Application> findById(Long id);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null
      @       && \result.get(i).getSeeker() != null
      @       && \result.get(i).getSeeker().getUser() != null
      @       && \result.get(i).getJob() != null);
      @*/
    List<Application> findByJobEmployerEmployerId(Long employerId);

    Long countByJob_Employer_EmployerId(Long employerId);

    Long countByJob_Employer_EmployerIdAndStatus(Long employerId, String status);
}