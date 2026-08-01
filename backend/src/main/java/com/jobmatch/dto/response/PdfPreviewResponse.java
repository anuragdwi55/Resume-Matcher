package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PdfPreviewResponse {

    private String filename;
    private String extractedText;
    private int characterCount;
    private String message;
}
