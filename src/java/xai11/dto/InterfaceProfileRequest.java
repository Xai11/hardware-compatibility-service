package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InterfaceProfileRequest(
        @NotBlank
        @Size(max = 255)
        @Schema(description = "Тип физического разъёма.", example = "HDMI Type A")
        String connector,

        @NotBlank
        @Size(max = 255)
        @Schema(description = "Название стандарта интерфейса.", example = "HDMI")
        String standard,

        @NotBlank
        @Size(max = 255)
        @Schema(description = "Версия стандарта интерфейса.", example = "2.0")
        String version
) {
}
