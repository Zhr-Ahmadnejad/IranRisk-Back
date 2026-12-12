package ir.riskstrategy.resume;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResumeMetadataResponse(
        boolean available,
        String fileName,
        Long fileSize,
        String contentType
) {
    public static ResumeMetadataResponse unavailable() {
        return new ResumeMetadataResponse(false, null, null, null);
    }

    public static ResumeMetadataResponse from(ResumeFile file) {
        return new ResumeMetadataResponse(true, file.getOriginalFilename(), file.getSizeBytes(), file.getContentType());
    }
}
