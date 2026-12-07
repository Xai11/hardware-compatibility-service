package xai11.dto;

import java.util.UUID;
import xai11.entities.PortDirection;

public record PortDto(
        UUID id,
        UUID componentId,
        UUID interfaceProfileId,
        String label,
        PortDirection direction
) {
}
