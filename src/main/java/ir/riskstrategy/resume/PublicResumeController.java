package ir.riskstrategy.resume;

import ir.riskstrategy.file.DownloadResponses;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/v1/pages/about/resume")
public class PublicResumeController {

    private final ResumeService resumeService;

    public PublicResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @GetMapping("/metadata")
    public ResumeMetadataResponse metadata() {
        return resumeService.metadata();
    }

    @GetMapping
    public ResponseEntity<FileSystemResource> download() {
        return DownloadResponses.attachment(resumeService.download(), "resume.pdf");
    }
}
