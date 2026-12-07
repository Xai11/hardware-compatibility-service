package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ComponentRequest(
        @NotBlank
        @Size(max = 255)
        @Schema(description = "Название или модель компонента.", example = "Видеоадаптер")
        String name,

        @NotBlank
        @Size(max = 255)
        @Schema(description = "Категория компонента.", example = "Адаптер")
        String category,

        @NotNull
        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        @Schema(description = "Стоимость в валюте каталога, неотрицательное число с точностью до двух знаков.", example = "1500.00")
        BigDecimal cost
) {
}
