package ir.riskstrategy.file;

import ir.riskstrategy.common.error.ApiException;
import ir.riskstrategy.common.error.ErrorCode;
import ir.riskstrategy.common.error.FieldErrorDetail;
import ir.riskstrategy.config.IranRiskProperties;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class LocalFileStorage implements FileStorage {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorage.class);
    private static final Set<String> CATEGORIES = Set.of(StorageCategory.RESUME, StorageCategory.ANDROID_APK, StorageCategory.TMP);
    private static final int BUFFER_SIZE = 8192;

    private final Path root;

    public LocalFileStorage(IranRiskProperties properties) {
        this.root = Path.of(properties.getStorage().getUploadDir()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void createDirectories() {
        try {
            for (String category : CATEGORIES) {
                Files.createDirectories(categoryDirectory(category));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Upload directory is not writable: " + root, exception);
        }
    }

    public Path temporaryDirectory() {
        return categoryDirectory(StorageCategory.TMP);
    }

    @Override
    public PendingUpload write(String category, InputStream input, long maxBytes) {
        Path directory = categoryDirectory(category);
        Path tempFile = directory.resolve(UUID.randomUUID() + ".part");
        MessageDigest digest = sha256();
        long size = 0;
        try (InputStream source = input; OutputStream output = Files.newOutputStream(tempFile, StandardOpenOption.CREATE_NEW)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = source.read(buffer)) >= 0) {
                size += read;
                if (size > maxBytes) {
                    throw fileRejected("File exceeds the maximum allowed size.");
                }
                digest.update(buffer, 0, read);
                output.write(buffer, 0, read);
            }
        } catch (ApiException exception) {
            deleteQuietly(tempFile);
            throw exception;
        } catch (IOException exception) {
            deleteQuietly(tempFile);
            log.error("Failed to store an upload in category {}", category, exception);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "The file could not be stored.");
        }
        return new PendingUpload(tempFile, size, HexFormat.of().formatHex(digest.digest()));
    }

    @Override
    public String promote(PendingUpload pending, String category, String extension) {
        String storageName = UUID.randomUUID() + extension;
        Path target = resolve(category, storageName);
        try {
            Files.move(pending.tempFile(), target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            try {
                Files.move(pending.tempFile(), target, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveException) {
                pending.close();
                log.error("Failed to move an upload into category {}", category, moveException);
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "The file could not be stored.");
            }
        } catch (IOException exception) {
            pending.close();
            log.error("Failed to move an upload into category {}", category, exception);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "The file could not be stored.");
        }
        pending.markConsumed();
        return storageName;
    }

    @Override
    public Path resolve(String category, String storageName) {
        if (storageName == null || !storageName.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(pdf|apk)")) {
            throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "The requested file was not found.");
        }
        Path file = categoryDirectory(category).resolve(storageName).normalize();
        if (!file.startsWith(root)) {
            throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "The requested file was not found.");
        }
        return file;
    }

    @Override
    public void deleteIfExists(String category, String storageName) {
        if (storageName == null || storageName.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(category, storageName));
        } catch (IOException exception) {
            log.error("Failed to delete stored file {}", storageName, exception);
        }
    }

    private Path categoryDirectory(String category) {
        if (!CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Unknown storage category");
        }
        Path directory = root.resolve(category).normalize();
        if (!directory.startsWith(root)) {
            throw new IllegalArgumentException("Storage category escapes the upload root");
        }
        return directory;
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Best-effort cleanup of a rejected upload.
        }
    }

    private static ApiException fileRejected(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.FILE_REJECTED, message,
                List.of(new FieldErrorDetail("file", message)));
    }
}
