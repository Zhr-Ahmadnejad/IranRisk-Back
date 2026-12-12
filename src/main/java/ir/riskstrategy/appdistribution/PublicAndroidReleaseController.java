package ir.riskstrategy.appdistribution;

import ir.riskstrategy.file.DownloadResponses;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/v1/app-distribution/android")
public class PublicAndroidReleaseController {

    private final AndroidReleaseService androidReleaseService;

    public PublicAndroidReleaseController(AndroidReleaseService androidReleaseService) {
        this.androidReleaseService = androidReleaseService;
    }

    @GetMapping
    public AndroidReleaseResponse.Public metadata() {
        return androidReleaseService.currentPublic();
    }

    @GetMapping("/download")
    public ResponseEntity<FileSystemResource> download() {
        return DownloadResponses.attachment(androidReleaseService.downloadPublished(), "app.apk");
    }
}
