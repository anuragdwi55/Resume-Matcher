package com.jobmatch.service.resume;

import com.jobmatch.algorithm.AlgorithmIndexService;
import com.jobmatch.dto.request.ResumeRequest;
import com.jobmatch.dto.response.PageResponse;
import com.jobmatch.dto.response.PdfPreviewResponse;
import com.jobmatch.dto.response.ResumeResponse;
import com.jobmatch.entity.Resume;
import com.jobmatch.entity.Skill;
import com.jobmatch.entity.SourceType;
import com.jobmatch.entity.User;
import com.jobmatch.exception.ResourceNotFoundException;
import com.jobmatch.repository.ResumeRepository;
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
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final TextSkillParser textSkillParser;
    private final PdfTextExtractor pdfTextExtractor;
    private final AlgorithmIndexService algorithmIndexService;

    @Transactional
    public ResumeResponse createFromText(ResumeRequest request) {
        User user = currentUserEntity();
        Set<Skill> skills = resolveSkills(request.getRawText(), request.getSkills());

        Resume resume = Resume.builder()
                .user(user)
                .title(request.getTitle().trim())
                .rawText(request.getRawText().trim())
                .experienceYears(request.getExperienceYears())
                .location(trimToNull(request.getLocation()))
                .parsedSummary(buildSummary(skills))
                .sourceType(SourceType.TEXT)
                .skills(new HashSet<>(skills))
                .build();

        Resume saved = resumeRepository.save(resume);
        algorithmIndexService.indexResume(saved);
        return toResponse(saved);
    }

    /**
     * Extract PDF text for UI preview without persisting.
     * Matching still only happens after the user confirms save/upload.
     */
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
    public ResumeResponse createFromPdf(
            MultipartFile file,
            String title,
            Integer experienceYears,
            String location
    ) {
        String extracted;
        try {
            extracted = pdfTextExtractor.extractText(file);
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read PDF: " + e.getMessage());
        }

        ResumeRequest request = new ResumeRequest();
        request.setTitle(title != null && !title.isBlank() ? title : defaultTitleFromFilename(file));
        request.setRawText(extracted);
        request.setExperienceYears(experienceYears);
        request.setLocation(location);

        User user = currentUserEntity();
        Set<Skill> skills = resolveSkills(extracted, List.of());

        Resume resume = Resume.builder()
                .user(user)
                .title(request.getTitle().trim())
                .rawText(extracted)
                .experienceYears(experienceYears)
                .location(trimToNull(location))
                .parsedSummary(buildSummary(skills))
                .sourceType(SourceType.PDF)
                .sourceFilename(file.getOriginalFilename())
                .skills(new HashSet<>(skills))
                .build();

        Resume saved = resumeRepository.save(resume);
        algorithmIndexService.indexResume(saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ResumeResponse> listMine(int page, int size) {
        Long userId = SecurityUtils.currentUserId();
        Page<Resume> result = resumeRepository.findByUserId(
                userId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        List<ResumeResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();

        return PageResponse.<ResumeResponse>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    @Transactional(readOnly = true)
    public ResumeResponse getMine(Long id) {
        Long userId = SecurityUtils.currentUserId();
        Resume resume = resumeRepository.findByUserIdAndIdWithSkills(userId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found: " + id));
        return toResponse(resume);
    }

    @Transactional
    public ResumeResponse updateMine(Long id, ResumeRequest request) {
        Long userId = SecurityUtils.currentUserId();
        Resume resume = resumeRepository.findByUserIdAndIdWithSkills(userId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found: " + id));

        Set<Skill> skills = resolveSkills(request.getRawText(), request.getSkills());

        resume.setTitle(request.getTitle().trim());
        resume.setRawText(request.getRawText().trim());
        resume.setExperienceYears(request.getExperienceYears());
        resume.setLocation(trimToNull(request.getLocation()));
        resume.setParsedSummary(buildSummary(skills));
        resume.getSkills().clear();
        resume.getSkills().addAll(skills);

        Resume saved = resumeRepository.save(resume);
        algorithmIndexService.indexResume(saved);
        return toResponse(saved);
    }

    @Transactional
    public void deleteMine(Long id) {
        Long userId = SecurityUtils.currentUserId();
        if (!resumeRepository.existsByIdAndUserId(id, userId)) {
            throw new ResourceNotFoundException("Resume not found: " + id);
        }
        resumeRepository.deleteById(id);
        algorithmIndexService.removeResume(id);
    }

    private Set<Skill> resolveSkills(String rawText, List<String> explicit) {
        Set<Skill> fromText = textSkillParser.extractSkills(rawText);
        Set<Skill> fromExplicit = textSkillParser.resolveExplicitSkills(explicit);
        Set<Skill> merged = new HashSet<>(fromText);
        merged.addAll(fromExplicit);
        return merged;
    }

    private User currentUserEntity() {
        Long userId = SecurityUtils.currentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private String buildSummary(Set<Skill> skills) {
        if (skills.isEmpty()) {
            return "No catalog skills detected yet.";
        }
        String joined = skills.stream()
                .map(Skill::getName)
                .sorted()
                .limit(12)
                .collect(Collectors.joining(", "));
        return "Detected skills: " + joined;
    }

    private String defaultTitleFromFilename(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "Uploaded Resume";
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

    private ResumeResponse toResponse(Resume resume) {
        List<String> skillNames = resume.getSkills() == null
                ? List.of()
                : resume.getSkills().stream().map(Skill::getName).sorted().toList();

        return ResumeResponse.builder()
                .id(resume.getId())
                .title(resume.getTitle())
                .rawText(resume.getRawText())
                .experienceYears(resume.getExperienceYears())
                .location(resume.getLocation())
                .parsedSummary(resume.getParsedSummary())
                .sourceType(resume.getSourceType())
                .sourceFilename(resume.getSourceFilename())
                .skills(skillNames)
                .createdAt(resume.getCreatedAt())
                .updatedAt(resume.getUpdatedAt())
                .build();
    }
}
