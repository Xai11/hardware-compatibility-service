package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

public record DirectCompatibilityResponse(
        Status status,
        List<Match> matches,
        @Schema(description = "Причина отсутствия совпадений. При успешной проверке — null.", nullable = true)
        Reason reason
) {
    public enum Status {
        COMPATIBLE,
        INCOMPATIBLE,
        INSUFFICIENT_DATA
    }

    public record Match(
            UUID sourcePortId,
            String sourcePortLabel,
            UUID targetPortId,
            String targetPortLabel,
            UUID signalModeId,
            String signalModeCode,
            UUID ruleId
    ) {
    }

    public record Reason(ReasonCode code, String message) {
    }

    public enum ReasonCode {
        NO_PORTS,
        NO_COMPATIBLE_DIRECTIONS,
        NO_CONNECTION_RULE,
        MISSING_PORT_MODES,
        NO_SHARED_MODE
    }
}
