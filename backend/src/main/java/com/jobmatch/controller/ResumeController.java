package com.jobmatch.controller;

import com.jobmatch.dto.request.ResumeRequest;
import com.jobmatch.dto.response.PageResponse;
import com.jobmatch.dto.response.PdfPreviewResponse;
import com.jobmatch.dto.response.ResumeResponse;
import com.jobmatch.service.resume.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
@Validated
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping
    public ResponseEntity<ResumeResponse> create(@Valid @RequestBody ResumeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resumeService.createFromText(request));
    }

    @PostMapping(value = "/preview-pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PdfPreviewResponse> previewPdf(@RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(resumeService.previewPdf(file));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeResponse> uploadPdf(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "experienceYears", required = false) Integer experienceYears,
            @RequestParam(value = "location", required = false) String location
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resumeService.createFromPdf(file, title, experienceYears, location));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ResumeResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(resumeService.listMine(page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResumeResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(resumeService.getMine(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResumeResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ResumeRequest request
    ) {
        return ResponseEntity.ok(resumeService.updateMine(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        resumeService.deleteMine(id);
        return ResponseEntity.noContent().build();
    }
}
