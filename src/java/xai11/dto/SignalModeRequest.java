package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignalModeRequest(
        @NotBlank
        @Size(max = 255)
        @Schema(description = "Уникальный код режима сигнала.", example = "VIDEO_1080P60")
        String code,

        @NotBlank
        @Schema(description = "Описание режима сигнала.", example = "Видео 1920 × 1080 с частотой 60 кадров/с")
        String description
) {
}
