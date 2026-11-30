package com.RevHire.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.RevHire.entity.Job;

import org.springframework.data.repository.query.Param;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Repository;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    Logger logger = LogManager.getLogger(JobRepository.class);

    /*@ also public behavior
      @   requires entity != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    <S extends Job> S save(S entity);

    /*@ also public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    java.util.Optional<Job> findById(Long id);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null && \result.get(i).getEmployer() != null);
      @*/
    List<Job> findByStatus(String status);

    List<Job> findByLocationContainingIgnoreCase(String location);

    List<Job> findByTitleContainingIgnoreCase(String title);

    List<Job> findBySalaryMinGreaterThanEqual(Long salary);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null && \result.get(i).getEmployer() != null);
      @*/
    List<Job> findByEmployerEmployerId(Long employerId);

    Long countByEmployerEmployerId(Long employerId);

    Long countByEmployerEmployerIdAndStatus(Long employerId, String status);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null && \result.get(i).getEmployer() != null);
      @*/
    List<Job> findByEmployerEmployerIdOrderByTitleAsc(Long employerId);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null && \result.get(i).getEmployer() != null);
      @*/
    List<Job> findByEmployerEmployerIdOrderByJobIdDesc(Long employerId);

    List<Job> findByTitleContainingIgnoreCaseAndLocationContainingIgnoreCaseAndStatus(
            String title,
            String location,
            String status
    );

    @Query("SELECT j FROM Job j WHERE " +
            "j.title LIKE :title AND " +
            "j.location LIKE :loc AND " +
            "j.experienceRequired >= :exp AND " +
            "j.educationRequired LIKE :edu AND " +
            "j.salaryMin >= :minSal AND " +
            "j.salaryMax <= :maxSal AND " +
            "j.jobType LIKE :type AND " +
            "j.status = :status")
    List<Job> findAdvanced(String title, String loc, Integer exp, String edu,
                           BigDecimal minSal, BigDecimal maxSal, String type, String status);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null && \result.get(i).getEmployer() != null);
      @*/
    @Query("""
SELECT j FROM Job j
WHERE (:title IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', :title, '%')))
AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
AND (:experience IS NULL OR j.experienceRequired >= :experience)
AND (:education IS NULL OR LOWER(j.educationRequired) LIKE LOWER(CONCAT('%', :education, '%')))
AND (:minSalary IS NULL OR j.salaryMin >= :minSalary)
AND (:maxSalary IS NULL OR j.salaryMax <= :maxSalary)
AND (:jobType IS NULL OR LOWER(j.jobType) LIKE LOWER(CONCAT('%', :jobType, '%')))
AND j.status = 'OPEN'
""")
    List<Job> advancedSearch(
            String title,
            String location,
            Integer experience,
            String education,
            Double minSalary,
            Double maxSalary,
            String jobType
    );

    /*@ public normal_behavior
      @   requires skill != null;
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int i; 0 <= i && i < \result.size();
      @       \result.get(i) != null && \result.get(i).getEmployer() != null);
      @*/
    @Query("""
SELECT j FROM Job j
WHERE (
LOWER(j.title) LIKE LOWER(CONCAT('%', :skill, '%'))
OR LOWER(j.educationRequired) LIKE LOWER(CONCAT('%', :skill, '%'))
)
AND j.status = 'OPEN'
ORDER BY j.createdAt DESC
""")
    List<Job> findRecommendedJobs(@Param("skill") String skill);
}