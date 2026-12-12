package ir.riskstrategy.cms.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AboutContent(
        @Valid @NotNull Banner banner,
        @NotBlank @Size(max = 4000) String introduction,
        @NotBlank @Size(max = 200) String achievementsTitle,
        @NotNull @Size(min = 1, max = 20) List<@Valid AchievementStat> achievementStats,
        @Valid @NotNull Vision vision,
        @NotBlank @Size(max = 200) String specializedFieldsTitle,
        @NotNull @Size(min = 1, max = 12) List<@Valid ServiceItem> services,
        @NotBlank @Size(max = 200) String keyAchievementsTitle,
        @NotBlank @Size(max = 300) String keyAchievementsIllustrationAlt,
        @NotNull @Size(min = 1, max = 30) List<@NotBlank @Size(max = 500) String> keyAchievements,
        @Valid @NotNull Mission mission,
        @Valid @NotNull ResumeCopy resume
) {
    public record Banner(
            @NotBlank @Size(max = 200) String title,
            @NotNull @Size(min = 1, max = 6) List<@NotBlank @Size(max = 300) String> subtitleLines,
            @NotBlank @Size(max = 200) String imageAlt
    ) {
    }

    public record AchievementStat(
            @NotBlank @Size(max = 32) String number,
            @NotBlank @Size(max = 200) String label,
            @NotBlank @Pattern(regexp = "opacity-40|opacity-100") String opacity
    ) {
    }

    public record Vision(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 2000) String description,
            @NotBlank @Size(max = 200) String mountainAlt
    ) {
    }

    public record ServiceItem(
            @NotBlank @Pattern(regexp = "about-icon-[1-6]") String iconKey,
            @NotBlank @Size(max = 300) String title
    ) {
    }

    public record Mission(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 4000) String description
    ) {
    }

    public record ResumeCopy(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 2000) String description,
            @NotBlank @Size(max = 255) String fileName,
            @NotBlank @Size(max = 100) String downloadButtonLabel,
            @NotBlank @Size(max = 300) String unavailableMessage
    ) {
    }
}
