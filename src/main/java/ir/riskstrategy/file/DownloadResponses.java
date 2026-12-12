package ir.riskstrategy.file;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public final class DownloadResponses {

    private DownloadResponses() {
    }

    public static ResponseEntity<FileSystemResource> attachment(StoredDownload download, String fallbackName) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDispositionNames.attachment(download.fileName(), fallbackName))
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(download.contentType()))
                .contentLength(download.size())
                .body(new FileSystemResource(download.path()));
    }
}
