package ir.riskstrategy.resume;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "resume_file")
public class ResumeFile {

    @Id
    private Short id = 1;

    @Column(name = "storage_name", nullable = false, length = 80)
    private String storageName;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(nullable = false, length = 64)
    private String sha256;

    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ResumeFile() {
    }

    public ResumeFile(String storageName, String originalFilename, long sizeBytes, String sha256, Instant createdAt) {
        this.storageName = storageName;
        this.originalFilename = originalFilename;
        this.contentType = "application/pdf";
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.createdAt = createdAt;
    }

    public String getStorageName() {
        return storageName;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replace(String storageName, String originalFilename, long sizeBytes, String sha256, Instant createdAt) {
        this.storageName = storageName;
        this.originalFilename = originalFilename;
        this.contentType = "application/pdf";
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.createdAt = createdAt;
    }
}
