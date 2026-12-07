package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import xai11.entities.PortDirection;

public record PortRequest(
        @NotNull
        @Schema(description = "UUID компонента, которому принадлежит порт.", example = "00000000-0000-0000-0000-000000000001")
        UUID componentId,

        @NotNull
        @Schema(description = "UUID профиля интерфейса порта.", example = "00000000-0000-0000-0000-000000000002")
        UUID interfaceProfileId,

        @NotBlank
        @Size(max = 255)
        @Schema(description = "Обозначение порта, уникальное в пределах компонента.", example = "HDMI OUT")
        String label,

        @NotNull
        @Schema(description = "IN — вход, OUT — выход, BIDIRECTIONAL — вход и выход.", example = "OUT")
        PortDirection direction
) {
}
