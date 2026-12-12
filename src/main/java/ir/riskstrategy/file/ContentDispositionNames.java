package ir.riskstrategy.file;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public final class ContentDispositionNames {

    private ContentDispositionNames() {
    }

    public static String attachment(String originalFilename, String fallback) {
        String base = safeBaseName(originalFilename, fallback);
        String encoded = URLEncoder.encode(base, StandardCharsets.UTF_8).replace("+", "%20");
        String ascii = base.replaceAll("[^\\x20-\\x7E]", "_").replace("\"", "");
        if (ascii.isBlank()) {
            ascii = fallback;
        }
        return "attachment; filename=\"" + ascii + "\"; filename*=UTF-8''" + encoded;
    }

    public static String safeBaseName(String originalFilename, String fallback) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return fallback;
        }
        String cleaned = originalFilename.replace("\r", "").replace("\n", "").replace("\0", "");
        String base = Path.of(cleaned).getFileName().toString();
        if (base.isBlank() || base.contains("..") || base.indexOf('/') >= 0 || base.indexOf('\\') >= 0) {
            return fallback;
        }
        return base.length() > 255 ? base.substring(0, 255) : base;
    }
}
