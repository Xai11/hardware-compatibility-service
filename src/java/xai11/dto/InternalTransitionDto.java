package xai11.dto;

import java.util.UUID;

public record InternalTransitionDto(
        UUID id,
        UUID inputPortModeId,
        UUID outputPortModeId
) {
}
