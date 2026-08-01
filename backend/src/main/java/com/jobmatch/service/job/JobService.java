package com.jobmatch.service.job;

import com.jobmatch.algorithm.AlgorithmIndexService;
import com.jobmatch.dto.request.JobRequest;
import com.jobmatch.dto.response.JobResponse;
import com.jobmatch.dto.response.PageResponse;
import com.jobmatch.dto.response.PdfPreviewResponse;
import com.jobmatch.entity.JobDescription;
import com.jobmatch.entity.Skill;
import com.jobmatch.entity.SourceType;
import com.jobmatch.entity.User;
import com.jobmatch.exception.ResourceNotFoundException;
import com.jobmatch.repository.JobDescriptionRepository;
import com.jobmatch.repository.UserRepository;
import com.jobmatch.security.SecurityUtils;
import com.jobmatch.util.PdfTextExtractor;
import com.jobmatch.util.TextSkillParser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobDescriptionRepository jobDescriptionRepository;
    private final UserRepository userRepository;
    private final TextSkillParser textSkillParser;
    private final PdfTextExtractor pdfTextExtractor;
    private final AlgorithmIndexService algorithmIndexService;

    @Transactional
    public JobResponse createFromText(JobRequest request) {
        User user = currentUserEntity();
        Set<Skill> skills = resolveSkills(request.getRawText(), request.getSkills());

        JobDescription job = JobDescription.builder()
                .user(user)
                .title(request.getTitle().trim())
                .company(trimToNull(request.getCompany()))
                .rawText(request.getRawText().trim())
                .location(trimToNull(request.getLocation()))
                .experienceRequired(request.getExperienceRequired())
                .sourceType(SourceType.TEXT)
                .skills(new HashSet<>(skills))
                .build();

        JobDescription saved = jobDescriptionRepository.save(job);
        algorithmIndexService.indexJob(saved);
        return toResponse(saved);
    }

    public PdfPreviewResponse previewPdf(MultipartFile file) {
        String extracted;
        try {
            extracted = pdfTextExtractor.extractText(file);
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read PDF: " + e.getMessage());
        }

        return PdfPreviewResponse.builder()
                .filename(file.getOriginalFilename())
                .extractedText(extracted)
                .characterCount(extracted.length())
                .message("Text extracted successfully. Review before saving.")
                .build();
    }

    @Transactional
    public JobResponse createFromPdf(
            MultipartFile file,
            String title,
            String company,
            String location,
            Integer experienceRequired
    ) {
        String extracted;
        try {
            extracted = pdfTextExtractor.extractText(file);
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read PDF: " + e.getMessage());
        }

        User user = currentUserEntity();
        Set<Skill> skills = resolveSkills(extracted, List.of());

        String resolvedTitle = title != null && !title.isBlank()
                ? title.trim()
                : defaultTitleFromFilename(file);

        JobDescription job = JobDescription.builder()
                .user(user)
                .title(resolvedTitle)
                .company(trimToNull(company))
                .rawText(extracted)
                .location(trimToNull(location))
                .experienceRequired(experienceRequired)
                .sourceType(SourceType.PDF)
                .sourceFilename(file.getOriginalFilename())
                .skills(new HashSet<>(skills))
                .build();

        JobDescription saved = jobDescriptionRepository.save(job);
        algorithmIndexService.indexJob(saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> list(int page, int size, boolean mineOnly) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<JobDescription> result;

        if (mineOnly) {
            Long userId = SecurityUtils.currentUserId();
            result = jobDescriptionRepository.findByUserId(userId, pageable);
        } else {
            result = jobDescriptionRepository.findAll(pageable);
        }

        List<JobResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();

        return PageResponse.<JobResponse>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    @Transactional(readOnly = true)
    public JobResponse getById(Long id) {
        JobDescription job = jobDescriptionRepository.findByIdWithSkills(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + id));
        return toResponse(job);
    }

    @Transactional
    public JobResponse updateMine(Long id, JobRequest request) {
        Long userId = SecurityUtils.currentUserId();
        JobDescription job = jobDescriptionRepository.findByUserIdAndIdWithSkills(userId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + id));

        Set<Skill> skills = resolveSkills(request.getRawText(), request.getSkills());

        job.setTitle(request.getTitle().trim());
        job.setCompany(trimToNull(request.getCompany()));
        job.setRawText(request.getRawText().trim());
        job.setLocation(trimToNull(request.getLocation()));
        job.setExperienceRequired(request.getExperienceRequired());
        job.getSkills().clear();
        job.getSkills().addAll(skills);

        JobDescription saved = jobDescriptionRepository.save(job);
        algorithmIndexService.indexJob(saved);
        return toResponse(saved);
    }

    @Transactional
    public void deleteMine(Long id) {
        Long userId = SecurityUtils.currentUserId();
        if (!jobDescriptionRepository.existsByIdAndUserId(id, userId)) {
            throw new ResourceNotFoundException("Job not found: " + id);
        }
        jobDescriptionRepository.deleteById(id);
        algorithmIndexService.removeJob(id);
    }

    private Set<Skill> resolveSkills(String rawText, List<String> explicit) {
        Set<Skill> merged = new HashSet<>(textSkillParser.extractSkills(rawText));
        merged.addAll(textSkillParser.resolveExplicitSkills(explicit));
        return merged;
    }

    private User currentUserEntity() {
        Long userId = SecurityUtils.currentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private String defaultTitleFromFilename(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "Uploaded Job Description";
        }
        return name.replaceAll("(?i)\\.pdf$", "");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private JobResponse toResponse(JobDescription job) {
        List<String> skillNames = job.getSkills() == null
                ? List.of()
                : job.getSkills().stream().map(Skill::getName).sorted().toList();

        Long ownerId = job.getUser() != null ? job.getUser().getId() : null;

        return JobResponse.builder()
                .id(job.getId())
                .title(job.getTitle())
                .company(job.getCompany())
                .rawText(job.getRawText())
                .location(job.getLocation())
                .experienceRequired(job.getExperienceRequired())
                .sourceType(job.getSourceType())
                .sourceFilename(job.getSourceFilename())
                .skills(skillNames)
                .ownerUserId(ownerId)
                .createdAt(job.getCreatedAt())
                .build();
    }
}
