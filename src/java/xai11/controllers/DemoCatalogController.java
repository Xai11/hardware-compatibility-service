package xai11.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import xai11.services.DemoCatalogService;

@RestController
@Tag(name = "Демо-каталог")
public class DemoCatalogController {

    private final DemoCatalogService service;

    public DemoCatalogController(DemoCatalogService service) {
        this.service = service;
    }

    @PostMapping("/api/demo-catalog")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Загрузить демонстрационный каталог")
    @ApiResponse(responseCode = "204", description = "Отсутствующие записи демо-каталога добавлены")
    @ApiResponse(responseCode = "409", description = "Загрузка отменена из-за конфликта с существующими данными",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(ref = "#/components/schemas/CatalogProblem")))
    public void load() {
        service.load();
    }
}
