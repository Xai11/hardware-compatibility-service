package xai11.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ComponentDto(
        UUID id,
        String name,
        String category,
        BigDecimal cost
) {
}
