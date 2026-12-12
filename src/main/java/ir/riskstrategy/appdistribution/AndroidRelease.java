package ir.riskstrategy.appdistribution;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "android_releases")
public class AndroidRelease {

    @Id
    private UUID id;

    @Column(name = "storage_name", nullable = false, length = 80)
    private String storageName;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(name = "version_name", nullable = false, length = 64)
    private String versionName;

    @Column(name = "version_code", nullable = false)
    private int versionCode;

    @Column(name = "release_notes")
    private String releaseNotes;

    @Column(name = "minimum_android_version", length = 32)
    private String minimumAndroidVersion;

    @Column(nullable = false)
    private boolean published;

    @Column(name = "current_release", nullable = false)
    private boolean currentRelease;

    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;

    protected AndroidRelease() {
    }

    public AndroidRelease(
            String storageName,
            String originalFilename,
            long sizeBytes,
            String sha256,
            String versionName,
            int versionCode,
            String releaseNotes,
            String minimumAndroidVersion,
            boolean published,
            Instant uploadedAt
    ) {
        this.id = UUID.randomUUID();
        this.storageName = storageName;
        this.originalFilename = originalFilename;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.versionName = versionName;
        this.versionCode = versionCode;
        this.releaseNotes = releaseNotes;
        this.minimumAndroidVersion = minimumAndroidVersion;
        this.published = published;
        this.currentRelease = true;
        this.uploadedAt = uploadedAt;
    }

    public String getStorageName() {
        return storageName;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public String getVersionName() {
        return versionName;
    }

    public int getVersionCode() {
        return versionCode;
    }

    public String getReleaseNotes() {
        return releaseNotes;
    }

    public String getMinimumAndroidVersion() {
        return minimumAndroidVersion;
    }

    public boolean isPublished() {
        return published;
    }

    public boolean isCurrentRelease() {
        return currentRelease;
    }

    public void setCurrentRelease(boolean currentRelease) {
        this.currentRelease = currentRelease;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}
