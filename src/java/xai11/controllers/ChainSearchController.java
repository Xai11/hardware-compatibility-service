package xai11.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import xai11.dto.ChainSearchResponse;
import xai11.services.ChainSearchService;

@RestController
@RequestMapping("/api/compatibility")
@Tag(name = "Совместимость", description = "Проверка соединений между аппаратными компонентами.")
public class ChainSearchController {

    private final ChainSearchService service;

    public ChainSearchController(ChainSearchService service) {
        this.service = service;
    }

    @GetMapping("/chains")
    @Operation(operationId = "searchCompatibilityChains", summary = "Найти цепочки сопряжения по бюджету",
            description = """
                    Стоимость складывается из цен промежуточных устройств. Прямое соединение стоит 0.
                    Выбранный режим проверяется на входе получателя. Внутренние переходы могут менять режим.
                    Маршруты сортируются по цене, числу промежуточных устройств, затем по UUID портов и режимов.
                    """)
    @ApiResponse(responseCode = "200", description = "Результат поиска в пределах заданной глубины",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ChainSearchResponse.class),
                    examples = {
                            @ExampleObject(name = "Маршруты превышают бюджет", value = """
                                    {
                                      "status": "OVER_BUDGET",
                                      "routes": [],
                                      "minOverBudgetCost": 1500.00,
                                      "hasMore": false
                                    }
                                    """),
                            @ExampleObject(name = "Маршрут не найден", value = """
                                    {
                                      "status": "NO_ROUTE",
                                      "routes": [],
                                      "minOverBudgetCost": null,
                                      "hasMore": false
                                    }
                                    """)
                    }))
    @ApiResponse(responseCode = "400",
            description = "Некорректные параметры, отрицательный бюджет или совпадающие UUID компонентов",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(ref = "#/components/schemas/CatalogProblem")))
    @ApiResponse(responseCode = "404", description = "Компонент или режим сигнала не найден",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(ref = "#/components/schemas/CatalogProblem")))
    public ChainSearchResponse search(
            @Parameter(description = "UUID компонента-источника",
                    example = "480e2e4a-9b91-5f07-a100-000000000008") @RequestParam UUID sourceComponentId,
            @Parameter(description = "UUID компонента-получателя",
                    example = "480e2e4a-9b91-5f07-a100-00000000000a") @RequestParam UUID targetComponentId,
            @Parameter(description = "Бюджет на промежуточные устройства с точностью до двух знаков после запятой",
                    example = "2000.00") @RequestParam @DecimalMin("0") BigDecimal budget,
            @Parameter(description = "UUID требуемого режима на входе получателя",
                    example = "480e2e4a-9b91-5f07-a100-000000000006")
            @RequestParam(required = false) UUID signalModeId,
            @Parameter(description = "Максимальное число промежуточных устройств. При 0 проверяется прямое соединение",
                    example = "1") @RequestParam(defaultValue = "3") @Min(0) @Max(5) int maxIntermediateComponents,
            @Parameter(description = "Максимальное число маршрутов в ответе")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit
    ) {
        if (sourceComponentId.equals(targetComponentId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "UUID компонентов должны различаться.");
        }
        if (budget.scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Бюджет должен содержать не более двух знаков после запятой.");
        }
        return service.search(sourceComponentId, targetComponentId, signalModeId, budget, maxIntermediateComponents, limit);
    }
}
