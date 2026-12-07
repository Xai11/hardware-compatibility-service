package xai11.dto;

import java.util.UUID;

public record ConnectionRuleDto(
        UUID id,
        UUID sourceProfileId,
        UUID targetProfileId,
        UUID signalModeId
) {
}
