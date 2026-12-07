package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ConnectionRuleRequest(
        @NotNull
        @Schema(description = "UUID профиля на стороне выхода.", example = "00000000-0000-0000-0000-000000000002")
        UUID sourceProfileId,

        @NotNull
        @Schema(description = "UUID профиля на стороне входа.", example = "00000000-0000-0000-0000-000000000002")
        UUID targetProfileId,

        @NotNull
        @Schema(description = "UUID общего режима сигнала.", example = "00000000-0000-0000-0000-000000000004")
        UUID signalModeId
) {
}
