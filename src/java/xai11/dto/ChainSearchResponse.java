package xai11.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ChainSearchResponse(
        Status status,
        List<Route> routes,
        @Schema(description = "Стоимость самого дешёвого завершённого маршрута выше бюджета либо null.", nullable = true)
        BigDecimal minOverBudgetCost,
        @Schema(description = "Есть дополнительные маршруты в бюджете за пределами limit.")
        boolean hasMore
) {
    public enum Status {
        FOUND,
        OVER_BUDGET,
        NO_ROUTE
    }

    public record Route(
            List<ComponentStep> components,
            List<Connection> connections,
            List<Transition> transitions,
            BigDecimal totalCost
    ) {
    }

    public record ComponentStep(UUID componentId, String name) {
    }

    public record Connection(Endpoint source, Endpoint target, UUID ruleId) {
    }

    public record Transition(UUID componentId, Endpoint input, Endpoint output, UUID transitionId) {
    }

    public record Endpoint(
            UUID portId,
            String portLabel,
            UUID signalModeId,
            String signalModeCode
    ) {
    }
}
