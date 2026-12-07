package xai11.dto;

import java.util.UUID;

public record InterfaceProfileDto(
        UUID id,
        String connector,
        String standard,
        String version
) {
}
