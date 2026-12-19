package com.RevHire.controller;

import java.util.List;
import java.util.ArrayList;

import com.RevHire.dto.JobRequestDTO;
import com.RevHire.dto.JobDTO;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.RevHire.entity.Job;
import com.RevHire.service.JobService;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Controller
@RequestMapping("/jobs")
@RequiredArgsConstructor
public class JobController {

    private static final Logger logger = LogManager.getLogger(JobController.class);

    private final JobService jobService;

    @GetMapping
    @ResponseBody
    public List<JobDTO> viewAllJobs() {
        logger.info("Fetching all open jobs");
        return jobService.getAllOpenJobs();
    }

    @GetMapping("/create")
    public String showCreateJobPage(HttpSession session, Model model) {
        logger.info("Opening create job page");

        if (session.getAttribute("loggedInUser") == null) {
            logger.warn("Unauthorized access to create job page");
            return "redirect:/auth/login";
        }
        return "employer/jobs/create-job";
    }

    @PostMapping("/create/{userId}")
    @ResponseBody
    public ResponseEntity<?> createJob(@PathVariable Long userId, @RequestBody JobRequestDTO jobDTO) {
        String safeTitle = jobDTO.getTitle() == null
                ? ""
                : jobDTO.getTitle().replaceAll("[\\r\\n\\t]", "_");
        logger.info("Creating job '{}' for userId {}", safeTitle, userId);
        Job job = mapToEntity(jobDTO);
        return ResponseEntity.ok(jobService.createJob(job, userId));
    }

    @GetMapping("/search")
    public String searchJobs(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Integer experience,
            @RequestParam(required = false) String companyName,
            @RequestParam(required = false) Double minSalary,
            @RequestParam(required = false) Double maxSalary,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) String sort,
            Model model
    ) {
        String safeTitle = title != null ? title.replaceAll("[\\r\\n\\t]", "_") : "null";
        String safeLocation = location != null ? location.replaceAll("[\\r\\n\\t]", "_") : "null";
        String safeCompany = companyName != null ? companyName.replaceAll("[\\r\\n\\t]", "_") : "null";
        String safeJobType = jobType != null ? jobType.replaceAll("[\\r\\n\\t]", "_") : "null";
        logger.info("Searching jobs with filters: title={}, location={}, experience={}, company={}, jobType={}",
                safeTitle, safeLocation, experience, safeCompany, safeJobType);

        List<JobDTO> jobs = new ArrayList<>(jobService.searchJobs(
                title,
                location,
                experience,
                companyName,
                minSalary,
                maxSalary,
                jobType
        ));
        if (sort != null) {
            String safeSort = sort.replaceAll("[\\r\\n\\t]", "_");
            logger.debug("Sorting jobs by {}", safeSort);
            switch (sort) {
                case "company":
                    jobs.sort((a, b) -> a.getCompanyName().compareToIgnoreCase(b.getCompanyName()));
                    break;

                case "salary":
                    jobs.sort((a, b) -> {
                        if (a.getSalaryMax() == null && b.getSalaryMax() == null) return 0;
                        if (a.getSalaryMax() == null) return -1;
                        if (b.getSalaryMax() == null) return 1;
                        return a.getSalaryMax().compareTo(b.getSalaryMax());
                    });
                    break;

                case "jobType":
                    jobs.sort((a, b) ->
                            a.getJobType().compareToIgnoreCase(b.getJobType())
                    );
                    break;
            }
        }
        model.addAttribute("jobs", jobs);
        logger.info("Search completed. Total jobs found: {}", jobs.size());
        return "jobs/search-results";
    }

    @GetMapping("/manage")
    public String showManageJobsPage(HttpSession session) {
        logger.info("Opening manage jobs page");

        if (session.getAttribute("loggedInUser") == null) {
            logger.warn("Unauthorized access to manage jobs page");
            return "redirect:/auth/login";
        }

        return "employer/jobs/manage-jobs";
    }

    @GetMapping("/jobs/{userId}")
    @ResponseBody
    public ResponseEntity<List<JobDTO>> getEmployerJobs(@PathVariable Long userId, @RequestParam(required = false) String sort) {
        String safeSort = sort != null ? sort.replaceAll("[\\r\\n\\t]", "_") : "null";
        logger.info("Fetching jobs for employer userId {} with sort {}", userId, safeSort);

        return ResponseEntity.ok(jobService.getEmployerJobsSorted(userId, sort));
    }

    @DeleteMapping("/jobs/{jobId}")
    @ResponseBody
    public ResponseEntity<?> deleteJob(@PathVariable Long jobId) {
        logger.warn("Deleting job with ID {}", jobId);
        jobService.deleteJob(jobId);
        return ResponseEntity.ok("Deleted successfully");
    }

        @PutMapping("/jobs/toggle/{jobId}")
    @ResponseBody
    public ResponseEntity<JobDTO> toggleJob(@PathVariable Long jobId) {
        logger.info("Toggling job status for jobId {}", jobId);
        return ResponseEntity.ok(jobService.toggleJobStatus(jobId));
    }

    @GetMapping("/jobs/edit/{jobId}")
    public String showEditJobPage(@PathVariable Long jobId, Model model, HttpSession session) {
        logger.info("Opening edit job page for jobId {}", jobId);

        if (session.getAttribute("loggedInUser") == null) {
            logger.warn("Unauthorized access to edit job page");
            return "redirect:/auth/login";
        }

        model.addAttribute("jobId", jobId);
        return "employer/jobs/edit-job";
    }

    @GetMapping("/get/{jobId}")
    @ResponseBody
    public ResponseEntity<JobDTO> getJobById(@PathVariable Long jobId) {
        logger.info("Fetching job details for jobId {}", jobId);
        return ResponseEntity.ok(jobService.getJobById(jobId));
    }

    @PutMapping("/update/{jobId}")
    @ResponseBody
    public ResponseEntity<?> updateJob(@PathVariable Long jobId, @RequestBody JobRequestDTO jobDTO) {
        logger.info("Updating job with ID {}", jobId);
        Job job = mapToEntity(jobDTO);
        return ResponseEntity.ok(jobService.updateJob(jobId, job));
    }

    private Job mapToEntity(JobRequestDTO dto) {
        Job job = new Job();
        job.setTitle(dto.getTitle());
        job.setDescription(dto.getDescription());
        job.setExperienceRequired(dto.getExperienceRequired());
        job.setEducationRequired(dto.getEducationRequired());
        job.setLocation(dto.getLocation());
        job.setSalaryMin(dto.getSalaryMin());
        job.setSalaryMax(dto.getSalaryMax());
        job.setJobType(dto.getJobType());
        job.setOpenings(dto.getOpenings());
        job.setStatus(dto.getStatus());
        job.setActive(dto.getActive());
        return job;
    }
}