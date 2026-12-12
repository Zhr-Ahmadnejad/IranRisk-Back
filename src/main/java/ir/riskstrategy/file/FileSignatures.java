package ir.riskstrategy.file;

import ir.riskstrategy.common.error.ApiException;
import ir.riskstrategy.common.error.ErrorCode;
import ir.riskstrategy.common.error.FieldErrorDetail;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class FileSignatures {

    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] ZIP = {'P', 'K', 3, 4};
    private static final int MAX_APK_ENTRIES = 20_000;

    private FileSignatures() {
    }

    public static void requirePdf(String originalFilename, Path file) {
        if (!endsWith(originalFilename, ".pdf")) {
            reject("Only a PDF file is accepted.");
        }
        byte[] header = readPrefix(file, PDF.length);
        for (int index = 0; index < PDF.length; index++) {
            if (header.length <= index || header[index] != PDF[index]) {
                reject("Only a PDF file is accepted.");
            }
        }
    }

    public static void requireApk(String originalFilename, Path file) {
        if (!endsWith(originalFilename, ".apk")) {
            reject("The file extension must be .apk.");
        }
        byte[] header = readPrefix(file, ZIP.length);
        for (int index = 0; index < ZIP.length; index++) {
            if (header.length <= index || header[index] != ZIP[index]) {
                reject("The file is not a valid Android APK.");
            }
        }
        try (ZipFile zip = new ZipFile(file.toFile())) {
            int entries = 0;
            boolean manifest = false;
            var enumeration = zip.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                entries++;
                if (entries > MAX_APK_ENTRIES) {
                    reject("The file is not a valid Android APK.");
                }
                if ("AndroidManifest.xml".equals(entry.getName())) {
                    manifest = true;
                    break;
                }
            }
            if (!manifest) {
                reject("The file is not a valid Android APK.");
            }
        } catch (IOException exception) {
            reject("The file is not a valid Android APK.");
        }
    }

    private static boolean endsWith(String filename, String suffix) {
        return filename != null && filename.toLowerCase(Locale.ROOT).endsWith(suffix);
    }

    private static byte[] readPrefix(Path file, int length) {
        byte[] buffer = new byte[length];
        try (InputStream input = Files.newInputStream(file)) {
            int read = input.read(buffer);
            if (read < length) {
                byte[] shortBuffer = new byte[Math.max(read, 0)];
                if (read > 0) {
                    System.arraycopy(buffer, 0, shortBuffer, 0, read);
                }
                return shortBuffer;
            }
            return buffer;
        } catch (IOException exception) {
            reject("The file could not be read.");
            return new byte[0];
        }
    }

    private static void reject(String message) {
        throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.FILE_REJECTED, message,
                List.of(new FieldErrorDetail("file", message)));
    }
}
