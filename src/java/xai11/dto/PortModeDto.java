package xai11.dto;

import java.util.UUID;

public record PortModeDto(
        UUID id,
        UUID portId,
        UUID signalModeId
) {
}
