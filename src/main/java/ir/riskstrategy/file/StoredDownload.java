package ir.riskstrategy.file;

import java.nio.file.Path;

public record StoredDownload(Path path, String fileName, String contentType, long size) {
}
