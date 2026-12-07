package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record PortModeRequest(
        @NotNull
        @Schema(description = "UUID порта, поддерживающего выбранный режим.", example = "00000000-0000-0000-0000-000000000003")
        UUID portId,

        @NotNull
        @Schema(description = "UUID поддерживаемого режима сигнала.", example = "00000000-0000-0000-0000-000000000004")
        UUID signalModeId
) {
}
