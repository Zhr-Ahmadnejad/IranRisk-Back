package ir.riskstrategy.cms.dto;

import java.time.Instant;

public record AboutAdminResponse(
        boolean hasUnpublishedChanges,
        Instant draftUpdatedAt,
        Instant publishedAt,
        AboutContent draft,
        AboutContent published
) {
}
