package ir.riskstrategy.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PendingUpload implements AutoCloseable {

    private final Path tempFile;
    private final long size;
    private final String sha256;
    private boolean consumed;

    PendingUpload(Path tempFile, long size, String sha256) {
        this.tempFile = tempFile;
        this.size = size;
        this.sha256 = sha256;
    }

    public Path tempFile() {
        return tempFile;
    }

    public long size() {
        return size;
    }

    public String sha256() {
        return sha256;
    }

    void markConsumed() {
        consumed = true;
    }

    @Override
    public void close() {
        if (consumed) {
            return;
        }
        consumed = true;
        try {
            Files.deleteIfExists(tempFile);
        } catch (IOException ignored) {
            // The temporary file is unreferenced. Leaving it is safer than failing the rejection path.
        }
    }
}
