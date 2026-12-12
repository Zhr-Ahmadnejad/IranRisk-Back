package ir.riskstrategy.auth.dto;

import java.util.List;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String username,
        List<String> roles
) {
}
