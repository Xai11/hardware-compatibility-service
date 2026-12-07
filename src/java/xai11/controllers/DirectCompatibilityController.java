package xai11.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import xai11.dto.DirectCompatibilityResponse;
import xai11.services.DirectCompatibilityService;

@RestController
@RequestMapping("/api/compatibility")
@Tag(name = "Совместимость", description = "Проверка соединений между аппаратными компонентами.")
public class DirectCompatibilityController {

    private final DirectCompatibilityService service;

    public DirectCompatibilityController(DirectCompatibilityService service) {
        this.service = service;
    }

    @GetMapping("/direct")
    @Operation(operationId = "checkDirectCompatibility", summary = "Проверить прямую совместимость",
            description = "Возвращает пары выходных и входных портов с общим режимом и разрешающим правилом.")
    @ApiResponse(responseCode = "200", description = "Результат проверки",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = DirectCompatibilityResponse.class),
                    examples = {
                            @ExampleObject(name = "Два выхода DP в режиме 1080p60", value = """
                                    {
                                      "status": "COMPATIBLE",
                                      "matches": [
                                        {
                                          "sourcePortId": "480e2e4a-9b91-5f07-a100-000000000017",
                                          "sourcePortLabel": "DP OUT 1",
                                          "targetPortId": "480e2e4a-9b91-5f07-a100-00000000001d",
                                          "targetPortLabel": "DP IN",
                                          "signalModeId": "480e2e4a-9b91-5f07-a100-000000000006",
                                          "signalModeCode": "DEMO_VIDEO_1080P60",
                                          "ruleId": "480e2e4a-9b91-5f07-a100-000000000051"
                                        },
                                        {
                                          "sourcePortId": "480e2e4a-9b91-5f07-a100-00000000001a",
                                          "sourcePortLabel": "DP OUT 2",
                                          "targetPortId": "480e2e4a-9b91-5f07-a100-00000000001d",
                                          "targetPortLabel": "DP IN",
                                          "signalModeId": "480e2e4a-9b91-5f07-a100-000000000006",
                                          "signalModeCode": "DEMO_VIDEO_1080P60",
                                          "ruleId": "480e2e4a-9b91-5f07-a100-000000000051"
                                        }
                                      ],
                                      "reason": null
                                    }
                                    """),
                            @ExampleObject(name = "Нет правила для DP → HDMI", value = """
                                    {
                                      "status": "INCOMPATIBLE",
                                      "matches": [],
                                      "reason": {
                                        "code": "NO_CONNECTION_RULE",
                                        "message": "Для направленной пары профилей в проверяемых режимах нет правила."
                                      }
                                    }
                                    """),
                            @ExampleObject(name = "Режимы порта не заполнены", value = """
                                    {
                                      "status": "INSUFFICIENT_DATA",
                                      "matches": [],
                                      "reason": {
                                        "code": "MISSING_PORT_MODES",
                                        "message": "У портов с применимым правилом не заполнены сведения о режимах."
                                      }
                                    }
                                    """)
                    }))
    @ApiResponse(responseCode = "400",
            description = "Отсутствует обязательный параметр, указан некорректный UUID или UUID компонентов совпадают",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(ref = "#/components/schemas/CatalogProblem")))
    @ApiResponse(responseCode = "404", description = "Компонент или режим сигнала не найден",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(ref = "#/components/schemas/CatalogProblem")))
    public DirectCompatibilityResponse check(
            @Parameter(description = "UUID компонента-источника",
                    example = "480e2e4a-9b91-5f07-a100-000000000008") @RequestParam UUID sourceComponentId,
            @Parameter(description = "UUID компонента-получателя",
                    example = "480e2e4a-9b91-5f07-a100-000000000009") @RequestParam UUID targetComponentId,
            @Parameter(description = "UUID режима сигнала. Если параметр пропущен, проверяются все режимы.",
                    example = "480e2e4a-9b91-5f07-a100-000000000006")
            @RequestParam(required = false) UUID signalModeId
    ) {
        if (sourceComponentId.equals(targetComponentId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "UUID компонентов должны различаться.");
        }
        return service.check(sourceComponentId, targetComponentId, signalModeId);
    }
}
