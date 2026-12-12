package ir.riskstrategy.appdistribution;

import ir.riskstrategy.common.error.ApiException;
import ir.riskstrategy.common.error.ErrorCode;
import ir.riskstrategy.common.error.FieldErrorDetail;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/admin/v1/app-distribution/android")
public class AndroidReleaseController {

    private final AndroidReleaseService androidReleaseService;

    public AndroidReleaseController(AndroidReleaseService androidReleaseService) {
        this.androidReleaseService = androidReleaseService;
    }

    @GetMapping
    public AndroidReleaseResponse current() {
        return androidReleaseService.currentAdmin();
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AndroidReleaseResponse replace(
            @RequestPart("file") MultipartFile file,
            @RequestParam("versionName") String versionName,
            @RequestParam("versionCode") int versionCode,
            @RequestParam(value = "releaseNotes", required = false) String releaseNotes,
            @RequestParam(value = "minimumAndroidVersion", required = false) String minimumAndroidVersion,
            @RequestParam("published") boolean published
    ) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.FILE_REJECTED, "An APK file is required.",
                    List.of(new FieldErrorDetail("file", "An APK file is required.")));
        }
        try {
            return androidReleaseService.replace(
                    file.getOriginalFilename(),
                    file.getInputStream(),
                    versionName,
                    versionCode,
                    releaseNotes,
                    minimumAndroidVersion,
                    published
            );
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.FILE_REJECTED, "An APK file is required.",
                    List.of(new FieldErrorDetail("file", "An APK file is required.")));
        }
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete() {
        androidReleaseService.deleteCurrent();
    }
}
