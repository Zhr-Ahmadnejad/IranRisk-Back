package ir.riskstrategy.appdistribution;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

public record AndroidReleaseResponse(
        boolean available,
        Boolean published,
        String versionName,
        Integer versionCode,
        String releaseNotes,
        String minimumAndroidVersion,
        Long fileSize,
        String sha256,
        String originalFileName,
        Instant uploadedAt
) {
    public static AndroidReleaseResponse unavailable() {
        return new AndroidReleaseResponse(false, false, null, null, null, null, null, null, null, null);
    }

    public static AndroidReleaseResponse admin(AndroidRelease release) {
        return new AndroidReleaseResponse(
                true,
                release.isPublished(),
                release.getVersionName(),
                release.getVersionCode(),
                release.getReleaseNotes(),
                release.getMinimumAndroidVersion(),
                release.getSizeBytes(),
                release.getSha256(),
                release.getOriginalFilename(),
                release.getUploadedAt()
        );
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Public(
            boolean available,
            String versionName,
            Integer versionCode,
            String releaseNotes,
            Long fileSize,
            String sha256,
            Instant uploadedAt
    ) {
        public static Public unavailable() {
            return new Public(false, null, null, null, null, null, null);
        }

        public static Public from(AndroidRelease release) {
            return new Public(
                    true,
                    release.getVersionName(),
                    release.getVersionCode(),
                    release.getReleaseNotes(),
                    release.getSizeBytes(),
                    release.getSha256(),
                    release.getUploadedAt()
            );
        }
    }
}
