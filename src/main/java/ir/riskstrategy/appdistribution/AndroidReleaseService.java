package ir.riskstrategy.appdistribution;

import ir.riskstrategy.common.error.ApiException;
import ir.riskstrategy.common.error.ErrorCode;
import ir.riskstrategy.common.error.FieldErrorDetail;
import ir.riskstrategy.config.IranRiskProperties;
import ir.riskstrategy.file.ContentDispositionNames;
import ir.riskstrategy.file.FileSignatures;
import ir.riskstrategy.file.FileStorage;
import ir.riskstrategy.file.PendingUpload;
import ir.riskstrategy.file.StorageCategory;
import ir.riskstrategy.file.StoredDownload;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class AndroidReleaseService {

    private final AndroidReleaseRepository releases;
    private final FileStorage storage;
    private final IranRiskProperties properties;
    private final Clock clock;
    private final TransactionTemplate transactions;

    public AndroidReleaseService(
            AndroidReleaseRepository releases,
            FileStorage storage,
            IranRiskProperties properties,
            Clock clock,
            PlatformTransactionManager transactionManager
    ) {
        this.releases = releases;
        this.storage = storage;
        this.properties = properties;
        this.clock = clock;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    public AndroidReleaseResponse currentAdmin() {
        return releases.findByCurrentReleaseTrue().map(AndroidReleaseResponse::admin).orElseGet(AndroidReleaseResponse::unavailable);
    }

    public AndroidReleaseResponse.Public currentPublic() {
        return releases.findByCurrentReleaseTrue()
                .filter(AndroidRelease::isPublished)
                .map(AndroidReleaseResponse.Public::from)
                .orElseGet(AndroidReleaseResponse.Public::unavailable);
    }

    public StoredDownload downloadPublished() {
        AndroidRelease release = releases.findByCurrentReleaseTrue()
                .filter(AndroidRelease::isPublished)
                .orElseThrow(this::missing);
        if (!Files.exists(storage.resolve(StorageCategory.ANDROID_APK, release.getStorageName()))) {
            throw missing();
        }
        return new StoredDownload(
                storage.resolve(StorageCategory.ANDROID_APK, release.getStorageName()),
                release.getOriginalFilename(),
                "application/vnd.android.package-archive",
                release.getSizeBytes()
        );
    }

    public AndroidReleaseResponse replace(
            String originalFilename,
            InputStream input,
            String versionName,
            int versionCode,
            String releaseNotes,
            String minimumAndroidVersion,
            boolean published
    ) {
        validateMetadata(versionName, versionCode, releaseNotes, minimumAndroidVersion);
        String safeName = ContentDispositionNames.safeBaseName(originalFilename, "app.apk");
        String storageName;
        long size;
        String sha256;
        try (PendingUpload pending = storage.write(StorageCategory.ANDROID_APK, input, properties.getStorage().getApkMaxBytes())) {
            FileSignatures.requireApk(safeName, pending.tempFile());
            size = pending.size();
            sha256 = pending.sha256();
            storageName = storage.promote(pending, StorageCategory.ANDROID_APK, ".apk");
        }
        try {
            transactions.executeWithoutResult(status -> save(
                    storageName, safeName, size, sha256, versionName.trim(), versionCode, blankToNull(releaseNotes), blankToNull(minimumAndroidVersion), published
            ));
        } catch (RuntimeException exception) {
            storage.deleteIfExists(StorageCategory.ANDROID_APK, storageName);
            throw exception;
        }
        return currentAdmin();
    }

    public void deleteCurrent() {
        String storageName = transactions.execute(status -> {
            AndroidRelease current = releases.findByCurrentReleaseTrue().orElse(null);
            if (current == null) {
                return null;
            }
            String name = current.getStorageName();
            releases.delete(current);
            return name;
        });
        storage.deleteIfExists(StorageCategory.ANDROID_APK, storageName);
    }

    private void save(
            String storageName,
            String originalFilename,
            long size,
            String sha256,
            String versionName,
            int versionCode,
            String releaseNotes,
            String minimumAndroidVersion,
            boolean published
    ) {
        releases.findByCurrentReleaseTrue().ifPresent(current -> current.setCurrentRelease(false));
        releases.flush();
        releases.save(new AndroidRelease(
                storageName,
                originalFilename,
                size,
                sha256,
                versionName,
                versionCode,
                releaseNotes,
                minimumAndroidVersion,
                published,
                Instant.now(clock)
        ));
    }

    private void validateMetadata(String versionName, int versionCode, String releaseNotes, String minimumAndroidVersion) {
        List<FieldErrorDetail> fields = new ArrayList<>();
        if (versionName == null || versionName.isBlank() || versionName.trim().length() > 64) {
            fields.add(new FieldErrorDetail("versionName", "Version name must be 1 to 64 characters."));
        }
        if (versionCode < 1) {
            fields.add(new FieldErrorDetail("versionCode", "Version code must be a positive integer."));
        }
        if (releaseNotes != null && releaseNotes.length() > 4000) {
            fields.add(new FieldErrorDetail("releaseNotes", "Release notes must be at most 4000 characters."));
        }
        if (minimumAndroidVersion != null && minimumAndroidVersion.length() > 32) {
            fields.add(new FieldErrorDetail("minimumAndroidVersion", "Minimum Android version must be at most 32 characters."));
        }
        if (!fields.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR, "Request validation failed.", fields);
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "No Android release is published.");
    }
}
