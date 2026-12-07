package xai11.dto;

import java.util.UUID;

public record SignalModeDto(
        UUID id,
        String code,
        String description
) {
}
