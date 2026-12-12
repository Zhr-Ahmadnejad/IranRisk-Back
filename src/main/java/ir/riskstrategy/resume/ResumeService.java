package ir.riskstrategy.resume;

import ir.riskstrategy.common.error.ApiException;
import ir.riskstrategy.common.error.ErrorCode;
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

@Service
public class ResumeService {

    private final ResumeFileRepository resumes;
    private final FileStorage storage;
    private final IranRiskProperties properties;
    private final Clock clock;
    private final TransactionTemplate transactions;

    public ResumeService(
            ResumeFileRepository resumes,
            FileStorage storage,
            IranRiskProperties properties,
            Clock clock,
            PlatformTransactionManager transactionManager
    ) {
        this.resumes = resumes;
        this.storage = storage;
        this.properties = properties;
        this.clock = clock;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    public ResumeMetadataResponse metadata() {
        return resumes.findById((short) 1).map(ResumeMetadataResponse::from).orElseGet(ResumeMetadataResponse::unavailable);
    }

    public StoredDownload download() {
        ResumeFile file = resumes.findById((short) 1).orElseThrow(this::missing);
        if (!Files.exists(storage.resolve(StorageCategory.RESUME, file.getStorageName()))) {
            throw missing();
        }
        return new StoredDownload(
                storage.resolve(StorageCategory.RESUME, file.getStorageName()),
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSizeBytes()
        );
    }

    public ResumeMetadataResponse replace(String originalFilename, InputStream input) {
        String safeName = ContentDispositionNames.safeBaseName(originalFilename, "resume.pdf");
        String storageName;
        long size;
        String sha256;
        try (PendingUpload pending = storage.write(StorageCategory.RESUME, input, properties.getStorage().getResumeMaxBytes())) {
            FileSignatures.requirePdf(safeName, pending.tempFile());
            size = pending.size();
            sha256 = pending.sha256();
            storageName = storage.promote(pending, StorageCategory.RESUME, ".pdf");
        }
        try {
            String previous = transactions.execute(status -> save(storageName, safeName, size, sha256));
            if (previous != null && !previous.equals(storageName)) {
                storage.deleteIfExists(StorageCategory.RESUME, previous);
            }
        } catch (RuntimeException exception) {
            storage.deleteIfExists(StorageCategory.RESUME, storageName);
            throw exception;
        }
        return metadata();
    }

    public void delete() {
        String storageName = transactions.execute(status -> {
            ResumeFile file = resumes.findById((short) 1).orElse(null);
            if (file == null) {
                return null;
            }
            String name = file.getStorageName();
            resumes.delete(file);
            return name;
        });
        storage.deleteIfExists(StorageCategory.RESUME, storageName);
    }

    private String save(String storageName, String originalFilename, long size, String sha256) {
        Instant now = Instant.now(clock);
        ResumeFile existing = resumes.findById((short) 1).orElse(null);
        if (existing == null) {
            resumes.save(new ResumeFile(storageName, originalFilename, size, sha256, now));
            return null;
        }
        String previous = existing.getStorageName();
        existing.replace(storageName, originalFilename, size, sha256, now);
        return previous;
    }

    private ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "No resume is published.");
    }
}
