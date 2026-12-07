package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record InternalTransitionRequest(
        @NotNull
        @Schema(description = "UUID режима входного или двунаправленного порта.", example = "00000000-0000-0000-0000-000000000005")
        UUID inputPortModeId,

        @NotNull
        @Schema(description = "UUID режима выходного или двунаправленного порта того же компонента.", example = "00000000-0000-0000-0000-000000000006")
        UUID outputPortModeId
) {
}
