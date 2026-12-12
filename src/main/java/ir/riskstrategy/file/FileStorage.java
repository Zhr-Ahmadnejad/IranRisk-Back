package ir.riskstrategy.file;

import java.io.InputStream;
import java.nio.file.Path;

public interface FileStorage {

    PendingUpload write(String category, InputStream input, long maxBytes);

    String promote(PendingUpload pending, String category, String extension);

    Path resolve(String category, String storageName);

    void deleteIfExists(String category, String storageName);
}
